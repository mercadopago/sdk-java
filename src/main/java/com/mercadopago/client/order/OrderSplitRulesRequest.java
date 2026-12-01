package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/** Amount allocation rule for Split Payments 1:N order creation. */
@Getter
@Builder
public class OrderSplitRulesRequest {

    /** Allocation mode for the amounts assigned to split receivers (for example, "fixed"). */
    private String amountType;
}
