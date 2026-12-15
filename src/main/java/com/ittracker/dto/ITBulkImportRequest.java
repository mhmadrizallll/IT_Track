
package com.ittracker.dto;

import java.util.List;

public record ITBulkImportRequest(
    List<ITRequestImportItem> requests,
    List<ITPaymentImportItem> payments
) {}
