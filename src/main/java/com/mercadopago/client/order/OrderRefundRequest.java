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

        /** Source-specific split participants to refund instead of transactions. */
        private List<?> splits;

        /** Typed builder entry points for the two mutually exclusive split refund schemas. */
        public static class OrderRefundRequestBuilder {
            /** Split 1:N refunds identify receivers by string receiver_id. */
            public OrderRefundRequestBuilder receiverSplits(List<OrderSplitRefundRequest> splits) {
                this.splits = splits;
                return this;
            }

            /** Checkout Pro refunds identify participants by numeric user_id. */
            public OrderRefundRequestBuilder userSplits(List<OrderUserSplitRefundRequest> splits) {
                this.splits = splits;
                return this;
            }
        }

        /** Creates a Checkout Pro refund body with numeric user identifiers. */
        public static OrderRefundRequest forUserSplits(List<OrderUserSplitRefundRequest> splits) {
            return OrderRefundRequest.builder().userSplits(splits).build();
        }

        /** Creates a Split 1:N refund body with string receiver identifiers. */
        public static OrderRefundRequest forReceiverSplits(List<OrderSplitRefundRequest> splits) {
            return OrderRefundRequest.builder().receiverSplits(splits).build();
        }
}

