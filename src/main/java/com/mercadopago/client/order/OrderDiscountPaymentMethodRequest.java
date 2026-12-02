package com.mercadopago.client.order;

import lombok.Getter;
import lombok.Builder;

/** OrderDiscountPaymentMethodRequest fields for the Orders API. */
@Getter
@Builder
public class OrderDiscountPaymentMethodRequest {

  /** Payment method type. */
  private String type;

  /** Discounted order total as a decimal string. */
  private String newTotalAmount;
}
