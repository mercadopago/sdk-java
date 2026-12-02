package com.mercadopago.client.order;

import lombok.Getter;
import lombok.Builder;
import java.util.List;

/** OrderDiscountsRequest fields for the Orders API. */
@Getter
@Builder
public class OrderDiscountsRequest {

  /** Discounts by payment method. */
  private List<OrderDiscountPaymentMethodRequest> paymentMethods;
}
