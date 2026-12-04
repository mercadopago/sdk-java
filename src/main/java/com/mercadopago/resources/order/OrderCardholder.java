package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderCardholder fields for the Orders API. */
@Getter
public class OrderCardholder {

  /** Cardholder name. */
  private String name;

  /** Cardholder identification. */
  private OrderCardholderIdentification identification;
}
