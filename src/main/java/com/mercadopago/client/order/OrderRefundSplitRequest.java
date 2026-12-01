package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;

/** Split participant selected for an order refund. */
@Builder
@Getter
public class OrderRefundSplitRequest {
  /** Identifier of the split participant to refund. */
  private Integer userId;

  /** Identifier of the receiver to refund in a split1n order. */
  private String receiverId;

  /** Optional amount to refund; when omitted, refunds the participant's full split amount. */
  private String amount;
}
