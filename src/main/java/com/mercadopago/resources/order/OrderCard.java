package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderCard fields for the Orders API. */
@Getter
public class OrderCard {

  /** Card identifier. */
  private String id;

  /** First six digits. */
  private String firstSixDigits;

  /** Last four digits. */
  private String lastFourDigits;

  /** Expiration month. */
  private Integer expirationMonth;

  /** Expiration year. */
  private Integer expirationYear;

  /** Cardholder information. */
  private OrderCardholder cardholder;
}
