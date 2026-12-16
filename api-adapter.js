(function () {
  "use strict";

  const API_BASE = "http://10.28.205.44:8080/api";

  async function request(path, method = "GET", data = null) {
    const options = {
      method,
      headers: {
        Accept: "application/json",
      },
    };

    if (data !== null) {
      options.headers["Content-Type"] = "application/json";
      options.body = JSON.stringify(data);
    }

    const response = await fetch(`${API_BASE}${path}`, options);

    if (!response.ok) {
      let message = `API ${path} gagal: HTTP ${response.status}`;

      try {
        const error = await response.json();
        message = error.detail || error.message || error.title || message;
      } catch (_) {}

      throw new Error(message);
    }

    if (response.status === 204) return null;

    return response.json();
  }

  async function get(path) {
    return request(path);
  }

  async function loadAll() {
    const [requests, payments, settings] = await Promise.all([
      get("/requests"),
      get("/payments"),
      get("/settings"),
    ]);

    return {
      version: 1,
      settings: {
        lists: settings.lists,
        currencies: settings.currencies,
        rptCur: settings.rptCur,
        defCur: settings.defCur,
      },
      requests: requests.map((r) => ({
        ...r,
        no: Number(r.no),
        qty: Number(r.qty ?? 0),
        est: Number(r.est ?? 0),
        act: Number(r.act ?? 0),
      })),
      payments: payments.map((p) => ({
        reqno: Number(p.reqno),
        pdesc: p.pdesc,
        invno: p.invno,
        invdate: p.invdate,
        amount: Number(p.amount ?? 0),
        expdate: p.expdate,
        progress: p.progress,
        actdate: p.actdate,
        remarks: p.remarks,
        _paymentId: Number(p.paymentId),
      })),
    };
  }

  async function createRequest(data) {
    return request("/requests", "POST", data);
  }

  async function importBulk(data) {
    return request("/import/bulk", "POST", data);
  }

  async function updateRequest(requestNo, data) {
    return request(`/requests/${encodeURIComponent(requestNo)}`, "PUT", data);
  }

  async function deleteRequest(requestNo) {
    return request(`/requests/${encodeURIComponent(requestNo)}`, "DELETE");
  }

  async function createPayment(data) {
    return request("/payments", "POST", data);
  }

  async function updatePayment(paymentId, data) {
    return request(`/payments/${encodeURIComponent(paymentId)}`, "PUT", data);
  }

  async function deletePayment(paymentId) {
    return request(`/payments/${encodeURIComponent(paymentId)}`, "DELETE");
  }

  async function updateSettingList(listKey, items) {
    return request(`/settings/lists/${encodeURIComponent(listKey)}`, "PUT", {
      items: items,
    });
  }

  async function createCurrency(data) {
    return request("/settings/currencies", "POST", data);
  }

  async function updateCurrency(code, data) {
    return request(
      `/settings/currencies/${encodeURIComponent(code)}`,
      "PUT",
      data,
    );
  }

  async function deleteCurrency(code) {
    return request(
      `/settings/currencies/${encodeURIComponent(code)}`,
      "DELETE",
    );
  }

  async function updatePreferences(data) {
    return request("/settings/preferences", "PUT", data);
  }

  window.ITTrackerApi = {
    loadAll,
    importBulk,

    createRequest,
    updateRequest,
    deleteRequest,

    createPayment,
    updatePayment,
    deletePayment,

    updateSettingList,

    createCurrency,
    updateCurrency,
    deleteCurrency,
    updatePreferences,
  };
})();


