package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderCardholderIdentification fields for the Orders API. */
@Getter
public class OrderCardholderIdentification {

  /** Document type. */
  private String type;

  /** Document number. */
  private String number;
}
