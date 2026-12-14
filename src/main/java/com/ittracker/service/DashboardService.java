
package com.ittracker.service;

import com.ittracker.entity.ITRequest;
import com.ittracker.entity.ITPayment;
import com.ittracker.repository.ITRequestRepository;
import com.ittracker.repository.ITPaymentRepository;
import com.ittracker.repository.CurrencyRepository;
import com.ittracker.repository.AppSettingRepository;
import com.ittracker.entity.AppSetting;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final ITRequestRepository requestRepository;
    private final ITPaymentRepository paymentRepository;
    private final CurrencyRepository currencyRepository;
    private final AppSettingRepository appSettingRepository;

    public DashboardService(
            ITRequestRepository requestRepository,
            ITPaymentRepository paymentRepository,
            CurrencyRepository currencyRepository,
            AppSettingRepository appSettingRepository) {
        this.requestRepository = requestRepository;
        this.paymentRepository = paymentRepository;
        this.currencyRepository = currencyRepository;
        this.appSettingRepository = appSettingRepository;
    }

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal ONE = BigDecimal.ONE;

    private BigDecimal n(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    private boolean cancelled(ITRequest r) {
        return "Cancelled".equals(r.getProcurementStatus())
                || "Cancelled".equals(r.getProjectStatus());
    }

    private String overall(ITRequest r) {
        if (cancelled(r)) return "Cancelled";

        String status = "IT Project".equals(r.getRequestType())
                ? r.getProjectStatus()
                : r.getProcurementStatus();

        return "Completed".equals(status)
                ? "Completed" : "In Progress";
    }

    private String paymentStatus(
            ITRequest r, BigDecimal paid,
            boolean hold, boolean processing, boolean requested) {

        if (cancelled(r)) return "N/A";

        BigDecimal payable = n(r.getActualCost()).compareTo(ZERO) > 0
                ? n(r.getActualCost()) : n(r.getEstimatedCost());

        if (paid.compareTo(ZERO) > 0
                && paid.compareTo(payable.subtract(new BigDecimal("0.005"))) >= 0)
            return "Fully Paid";

        if (paid.compareTo(ZERO) > 0) return "Partially Paid";
        if (hold) return "Payment On Hold";
        if (processing) return "Payment Processing";
        if (requested) return "Payment Requested";

        return "Unpaid";
    }

    private static class RequestCalc {
        ITRequest request;
        List<PaymentCalc> payments = new ArrayList<>();
        String overall;
        String payStatus;
        BigDecimal payable = ZERO;
        BigDecimal paid = ZERO;
        BigDecimal outstanding = ZERO;
        BigDecimal scheduled = ZERO;
        BigDecimal unscheduled = ZERO;
        BigDecimal rate = ZERO;
        BigDecimal payableR = ZERO;
        BigDecimal paidR = ZERO;
        BigDecimal outstandingR = ZERO;
        BigDecimal unscheduledR = ZERO;
        int monthKey;
        long lateDelivery;
        long lateCompletion;
        boolean noPlan;
        boolean alert;
    }

    private static class PaymentCalc {
        ITPayment payment;
        RequestCalc request;
        BigDecimal amount = ZERO;
        BigDecimal amountR = ZERO;
        long late;
        int expectedMonth;
        int paidMonth;
        boolean paid;
        boolean open;
    }

    public Map<String, Object> getDashboard(
            Integer year,
            Integer month,
            String factory,
            String type,
            String pic,
            String pay) {

        LocalDate today = LocalDate.now();

        List<ITRequest> requests = requestRepository.findAll();
        List<ITPayment> payments = paymentRepository.findAll();

        Map<String, BigDecimal> rates = new HashMap<>();

        currencyRepository.findAll().forEach(c ->
                rates.put(c.getCurrencyCode(), n(c.getExchangeRate())));

        String rptCur = appSettingRepository.findById("RPT_CUR")
                .map(AppSetting::getSettingValue).orElse("TWD");

        String defCur = appSettingRepository.findById("DEF_CUR")
                .map(AppSetting::getSettingValue).orElse("IDR");

        BigDecimal rptRate = rates.getOrDefault(rptCur, ONE);
        if (rptRate.compareTo(ZERO) <= 0) rptRate = ONE;

        Map<Long, RequestCalc> requestMap = new LinkedHashMap<>();
        List<RequestCalc> all = new ArrayList<>();

        for (ITRequest r : requests) {
            RequestCalc q = new RequestCalc();
            q.request = r;
            q.overall = overall(r);

            String currency = r.getCurrencyCode() == null
                    ? defCur : r.getCurrencyCode();

            q.rate = rates.getOrDefault(currency, ZERO)
                    .divide(rptRate, 10, RoundingMode.HALF_UP);

            q.payable = cancelled(r) ? ZERO
                    : n(r.getActualCost()).compareTo(ZERO) > 0
                    ? n(r.getActualCost()) : n(r.getEstimatedCost());

            q.monthKey = r.getRequestDate() == null ? 0
                    : r.getRequestDate().getYear() * 100
                    + r.getRequestDate().getMonthValue();

            requestMap.put(r.getRequestNo(), q);
            all.add(q);
        }

        List<PaymentCalc> allPayments = new ArrayList<>();

        for (ITPayment p : payments) {
            PaymentCalc pc = new PaymentCalc();
            pc.payment = p;
            pc.amount = n(p.getPaymentAmount());

            Long requestNo = p.getRequest() == null
                    ? null : p.getRequest().getRequestNo();

            RequestCalc q = requestNo == null
                    ? null : requestMap.get(requestNo);

            pc.request = q;
            pc.paid = p.getActualPaymentDate() != null;
            pc.open = q != null && !pc.paid && !cancelled(q.request);

            if (q != null) {
                pc.amountR = pc.amount.multiply(q.rate);
                q.payments.add(pc);
            }

            if (pc.open && p.getExpectedPaymentDate() != null) {
                pc.late = Math.max(0,
                        daysBetween(p.getExpectedPaymentDate(), today));
                pc.expectedMonth =
                        p.getExpectedPaymentDate().getYear() * 100
                        + p.getExpectedPaymentDate().getMonthValue();
            }

            if (pc.paid && p.getActualPaymentDate() != null) {
                pc.paidMonth =
                        p.getActualPaymentDate().getYear() * 100
                        + p.getActualPaymentDate().getMonthValue();
            }

            allPayments.add(pc);
        }

        for (RequestCalc q : all) {
            boolean hold = false;
            boolean processing = false;
            boolean requested = false;
            LocalDate earliestExpected = null;
            LocalDate latestPaid = null;

            for (PaymentCalc pc : q.payments) {
                ITPayment p = pc.payment;

                if (pc.paid) {
                    q.paid = q.paid.add(pc.amount);
                    LocalDate date = p.getActualPaymentDate();
                    if (latestPaid == null || date.isAfter(latestPaid))
                        latestPaid = date;
                }

                if (pc.open) {
                    q.scheduled = q.scheduled.add(pc.amount);
                    LocalDate date = p.getExpectedPaymentDate();

                    if (date != null
                            && (earliestExpected == null
                            || date.isBefore(earliestExpected)))
                        earliestExpected = date;
                }

                String status = p.getPaymentProgress();
                if ("Payment On Hold".equals(status)) hold = true;
                if ("Payment Processing".equals(status)) processing = true;
                if ("Payment Requested".equals(status)) requested = true;
            }

            q.outstanding = q.payable.subtract(q.paid).max(ZERO);
            q.unscheduled = q.outstanding.subtract(q.scheduled).max(ZERO);
            q.payStatus = paymentStatus(q.request, q.paid,
                    hold, processing, requested);

            q.payableR = q.payable.multiply(q.rate);
            q.paidR = q.paid.multiply(q.rate);
            q.outstandingR = q.outstanding.multiply(q.rate);
            q.unscheduledR = q.unscheduled.multiply(q.rate);

            ITRequest r = q.request;

            if (!cancelled(r)
                    && !"Completed".equals(q.overall)
                    && r.getExpectedDeliveryDate() != null
                    && r.getActualDeliveryDate() == null
                    && !"Fully Delivered".equals(r.getProcurementStatus())
                    && !"Completed".equals(r.getProcurementStatus())) {
                q.lateDelivery = Math.max(0,
                        daysBetween(r.getExpectedDeliveryDate(), today));
            }

            if ("In Progress".equals(q.overall)
                    && r.getExpectedCompletionDate() != null
                    && r.getActualCompletionDate() == null) {
                q.lateCompletion = Math.max(0,
                        daysBetween(r.getExpectedCompletionDate(), today));
            }

            boolean deliveredOrCompleted =
                    r.getActualDeliveryDate() != null
                    || r.getActualCompletionDate() != null
                    || "Fully Delivered".equals(r.getProcurementStatus())
                    || "Completed".equals(r.getProcurementStatus())
                    || "Completed".equals(r.getProjectStatus());

            q.noPlan = !cancelled(r)
                    && q.unscheduled.compareTo(new BigDecimal("0.005")) > 0
                    && deliveredOrCompleted;

            q.alert = q.lateDelivery > 0
                    || q.lateCompletion > 0
                    || q.noPlan
                    || q.payments.stream().anyMatch(x -> x.late > 0);
        }

        List<RequestCalc> filtered = all.stream()
                .filter(q -> q.request.getRequestNo() != null)
                .filter(q -> year == null || q.monthKey / 100 == year)
                .filter(q -> month == null || q.monthKey % 100 == month)
                .filter(q -> factory == null || factory.isBlank()
                        || "All".equals(factory)
                        || factory.equals(q.request.getFactory()))
                .filter(q -> type == null || type.isBlank()
                        || "All".equals(type)
                        || type.equals(q.request.getRequestType()))
                .filter(q -> pic == null || pic.isBlank()
                        || "All".equals(pic)
                        || pic.equals(q.request.getPic()))
                .filter(q -> pay == null || pay.isBlank()
                        || "All".equals(pay)
                        || pay.equals(q.payStatus))
                .collect(Collectors.toList());

        List<PaymentCalc> filteredPayments = allPayments.stream()
                .filter(p -> p.request != null && filtered.contains(p.request))
                .collect(Collectors.toList());

        Map<String, Object> kpi = buildKpi(
                filtered, filteredPayments, today);

        int chartYear = year == null ? today.getYear() : year;
        List<Map<String, Object>> months =
                buildMonths(all, allPayments, chartYear, factory, type, pic, pay);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("today", today.toString());
        result.put("rptCur", rptCur);
        result.put("kpi", kpi);
        result.put("months", months);
        result.put("byFactory", buildGroups(filtered, true));
        result.put("byPic", buildGroups(filtered, false));
        result.put("proc", distribution(filtered, "proc"));
        result.put("proj", distribution(filtered, "proj"));
        result.put("pay", distribution(filtered, "pay"));
        result.put("next", buildNext(filteredPayments, today));

        return result;
    }

    private Map<String, Object> buildKpi(
            List<RequestCalc> rows,
            List<PaymentCalc> payments,
            LocalDate today) {

        long active = rows.stream()
                .filter(q -> !cancelled(q.request)).count();

        Map<String, Object> k = new LinkedHashMap<>();
        k.put("total", rows.size());
        k.put("active", active);
        k.put("cancelled", rows.size() - active);
        k.put("inprog", rows.stream()
                .filter(q -> "In Progress".equals(q.overall)).count());
        k.put("completed", rows.stream()
                .filter(q -> "Completed".equals(q.overall)).count());
        k.put("withAlerts", rows.stream().filter(q -> q.alert).count());
        k.put("fullyPaid", rows.stream()
                .filter(q -> "Fully Paid".equals(q.payStatus)).count());
        k.put("notPaid", active - rows.stream()
                .filter(q -> !cancelled(q.request)
                        && "Fully Paid".equals(q.payStatus)).count());

        k.put("paid", sum(rows, q -> q.paidR));
        k.put("cost", sum(rows, q -> q.payableR));
        k.put("out", sum(rows, q -> q.outstandingR));
        k.put("unsched", sum(rows, q -> q.unscheduledR));

        int thisMonth = today.getYear() * 100 + today.getMonthValue();
        int nextMonth = YearMonth.from(today).plusMonths(1).getYear() * 100
                + YearMonth.from(today).plusMonths(1).getMonthValue();

        k.put("dueThis", sumPayments(payments,
                p -> p.expectedMonth == thisMonth));
        k.put("dueThisN", payments.stream()
                .filter(p -> p.expectedMonth == thisMonth).count());
        k.put("dueNext", sumPayments(payments,
                p -> p.expectedMonth == nextMonth));
        k.put("dueNextN", payments.stream()
                .filter(p -> p.expectedMonth == nextMonth).count());

        k.put("opay", payments.stream().filter(p -> p.late > 0).count());
        k.put("opayAmt", sumPayments(payments, p -> p.late > 0));
        k.put("odel", rows.stream().filter(q -> q.lateDelivery > 0).count());
        k.put("ocomp", rows.stream().filter(q -> q.lateCompletion > 0).count());
        k.put("noplan", rows.stream().filter(q -> q.noPlan).count());
        k.put("noplanAmt", sum(rows,
                q -> q.noPlan ? q.unscheduledR : ZERO));

        return k;
    }

    private interface RequestValue {
        BigDecimal get(RequestCalc q);
    }

    private BigDecimal sum(List<RequestCalc> rows, RequestValue fn) {
        return rows.stream().map(fn::get)
                .reduce(ZERO, BigDecimal::add);
    }

    private interface PaymentFilter {
        boolean test(PaymentCalc p);
    }

    private BigDecimal sumPayments(
            List<PaymentCalc> rows, PaymentFilter filter) {
        return rows.stream().filter(filter::test)
                .map(p -> p.amountR)
                .reduce(ZERO, BigDecimal::add);
    }

    private List<Map<String, Object>> buildMonths(
            List<RequestCalc> rows,
            List<PaymentCalc> payments,
            int year,
            String factory, String type, String pic, String pay) {

        List<Map<String, Object>> result = new ArrayList<>();

        for (int m = 1; m <= 12; m++) {
            final int key = year * 100 + m;

            List<RequestCalc> selected = rows.stream()
                    .filter(q -> q.request.getRequestNo() != null)
                    .filter(q -> q.monthKey > 0)
                    .filter(q -> factory == null || factory.isBlank()
                            || "All".equals(factory)
                            || factory.equals(q.request.getFactory()))
                    .filter(q -> type == null || type.isBlank()
                            || "All".equals(type)
                            || type.equals(q.request.getRequestType()))
                    .filter(q -> pic == null || pic.isBlank()
                            || "All".equals(pic)
                            || pic.equals(q.request.getPic()))
                    .filter(q -> pay == null || pay.isBlank()
                            || "All".equals(pay) || pay.equals(q.payStatus))
                    .collect(Collectors.toList());

            List<PaymentCalc> selectedPayments = payments.stream()
                    .filter(p -> p.request != null && selected.contains(p.request))
                    .collect(Collectors.toList());

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("m", m);
            item.put("req", sum(selected.stream()
                    .filter(q -> q.monthKey == key).toList(),
                    q -> q.request.getEstimatedCost() == null
                            ? ZERO : q.request.getEstimatedCost().multiply(q.rate)));
            item.put("paid", sumPayments(selectedPayments,
                    p -> p.paidMonth == key));
            item.put("unpaid", sumPayments(selectedPayments,
                    p -> p.expectedMonth == key));

            result.add(item);
        }

        return result;
    }

    private List<Map<String, Object>> buildGroups(
            List<RequestCalc> rows, boolean byFactory) {

        Map<String, List<RequestCalc>> grouped = rows.stream()
                .collect(Collectors.groupingBy(
                        q -> byFactory ? q.request.getFactory()
                                : q.request.getPic(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<Map<String, Object>> result = new ArrayList<>();

        grouped.forEach((name, list) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", name == null ? "" : name);
            item.put("count", list.size());
            item.put("inprog", list.stream()
                    .filter(q -> "In Progress".equals(q.overall)).count());
            item.put("out", sum(list, q -> q.outstandingR));

            if (!byFactory) {
                item.put("completed", list.stream()
                        .filter(q -> "Completed".equals(q.overall)).count());
                item.put("alerts", list.stream().filter(q -> q.alert).count());
            }

            result.add(item);
        });

        return result;
    }

    private List<Map<String, Object>> distribution(
            List<RequestCalc> rows, String kind) {

        Map<String, Long> counts = new LinkedHashMap<>();

        for (RequestCalc q : rows) {
            String value = switch (kind) {
                case "proc" -> q.request.getProcurementStatus();
                case "proj" -> q.request.getProjectStatus();
                default -> q.payStatus;
            };

            if (value != null && !value.isBlank())
                counts.merge(value, 1L, Long::sum);
        }

        return counts.entrySet().stream().map(e -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", e.getKey());
            item.put("count", e.getValue());
            return item;
        }).collect(Collectors.toList());
    }

    private List<Map<String, Object>> buildNext(
            List<PaymentCalc> payments, LocalDate today) {

        return payments.stream()
                .filter(p -> p.open && p.payment.getExpectedPaymentDate() != null)
                .sorted(Comparator.comparing(
                        p -> p.payment.getExpectedPaymentDate()))
                .limit(20)
                .map(p -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("date", p.payment.getExpectedPaymentDate());
                    item.put("factory", p.request.request.getFactory());
                    item.put("item", p.request.request.getItem());
                    item.put("amount", p.amountR);
                    item.put("days", daysBetween(today,
                            p.payment.getExpectedPaymentDate()));
                    item.put("requestNo", p.request.request.getRequestNo());
                    return item;
                }).collect(Collectors.toList());
    }
}
