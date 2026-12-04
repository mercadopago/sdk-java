package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/** Receiver and assigned amount for a Split Payments 1:N order creation request. */
@Getter
@Builder
public class OrderSplitRequest {
  /** Receiver identifier: owner user ID or partner consent UUID. */
  private String receiverId;

  /** Receiver role, such as owner or partner. */
  private String receiverType;

  /** Amount assigned to this receiver, represented as a decimal string. */
  private String amount;

  /** Description of this split portion. */
  private String description;
}
