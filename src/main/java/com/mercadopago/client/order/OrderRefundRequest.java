package com.mercadopago.client.order;

import lombok.Builder;
import lombok.Getter;
import java.util.List;

/**
 * Request object for initiating a refund on an order. Contains the list of transaction payments
 * to be refunded, each specifying the payment ID and the amount to refund.
 */
@Builder
@Getter
public class OrderRefundRequest {

        /** List of payment refund details within the transaction to be refunded. */
        private List<OrderRefundPaymentRequest> transactions;

        /**
         * Refund split participants through the same public refund request as transactions.
         * An omitted list preserves bodyless total refunds; each participant may carry an
         * optional amount for a partial split refund.
         */
        /** Optional split participants to refund; mutually exclusive with transactions. */
        private List<OrderRefundSplitRequest> splits;
}

