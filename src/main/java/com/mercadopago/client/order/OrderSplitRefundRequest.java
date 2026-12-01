package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/** Receiver and optional amount for a Split Payments 1:N order refund. */
@Builder
@Getter
public class OrderSplitRefundRequest {

  /** Identifier of the receiver in the original split order. */
  private String receiverId;

  /** Amount to refund as a decimal string; omit to refund the receiver's full portion. */
  private String amount;
}
