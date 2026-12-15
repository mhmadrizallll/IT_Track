
package com.ittracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ITRequestImportItem(
    Long no,
    String factory,
    String item,
    String rtype,
    String category,
    String dept,
    String requester,
    String pic,
    LocalDate reqdate,
    String desc,
    BigDecimal qty,
    String cur,
    BigDecimal est,
    BigDecimal act,
    String bpm,
    String bpmst,
    String po,
    String vendor,
    String procst,
    String projst,
    LocalDate expdel,
    LocalDate actdel,
    String accept,
    LocalDate expcomp,
    LocalDate actcomp,
    String pending,
    String remarks
) {}
