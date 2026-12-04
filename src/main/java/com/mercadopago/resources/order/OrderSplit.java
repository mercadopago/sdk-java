package com.mercadopago.resources.order;

import lombok.Getter;

/** OrderSplit fields for the Orders API. */
@Getter
public class OrderSplit {

  /** Owner user ID or partner consent UUID. */
  private String receiverId;

  /** Receiver role. */
  private String receiverType;

  /** Assigned amount in the configured allocation unit. */
  private String amount;

  /** Allocation description. */
  private String description;
}
