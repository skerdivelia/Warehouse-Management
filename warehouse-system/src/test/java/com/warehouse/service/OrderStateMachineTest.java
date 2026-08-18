package com.warehouse.service;

import com.warehouse.enums.OrderStatus;
import com.warehouse.exception.InvalidOrderStateException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderStateMachineTest {

    @Test
    void createdCanTransitionToAwaitingApproval() {
        assertDoesNotThrow(() ->
                OrderStateMachine.assertTransition(OrderStatus.CREATED, OrderStatus.AWAITING_APPROVAL));
    }

    @Test
    void fulfilledCannotTransitionAnywhere() {
        assertThrows(InvalidOrderStateException.class, () ->
                OrderStateMachine.assertTransition(OrderStatus.FULFILLED, OrderStatus.CANCELED));
    }

    @Test
    void awaitingApprovalCanBeApprovedOrDeclined() {
        assertDoesNotThrow(() ->
                OrderStateMachine.assertTransition(OrderStatus.AWAITING_APPROVAL, OrderStatus.APPROVED));
        assertDoesNotThrow(() ->
                OrderStateMachine.assertTransition(OrderStatus.AWAITING_APPROVAL, OrderStatus.DECLINED));
    }

    @Test
    void editableOnlyWhenCreatedOrDeclined() {
        assertDoesNotThrow(() -> OrderStateMachine.assertEditable(OrderStatus.CREATED));
        assertDoesNotThrow(() -> OrderStateMachine.assertEditable(OrderStatus.DECLINED));
        assertThrows(InvalidOrderStateException.class,
                () -> OrderStateMachine.assertEditable(OrderStatus.APPROVED));
    }

    @Test
    void cannotCancelFulfilledUnderDeliveryOrAlreadyCanceled() {
        assertThrows(InvalidOrderStateException.class,
                () -> OrderStateMachine.assertCancelable(OrderStatus.FULFILLED));
        assertThrows(InvalidOrderStateException.class,
                () -> OrderStateMachine.assertCancelable(OrderStatus.UNDER_DELIVERY));
        assertThrows(InvalidOrderStateException.class,
                () -> OrderStateMachine.assertCancelable(OrderStatus.CANCELED));
        assertDoesNotThrow(() -> OrderStateMachine.assertCancelable(OrderStatus.CREATED));
        assertDoesNotThrow(() -> OrderStateMachine.assertCancelable(OrderStatus.APPROVED));
    }

    @Test
    void submittableOnlyFromCreatedOrDeclined() {
        assertDoesNotThrow(() -> OrderStateMachine.assertSubmittable(OrderStatus.CREATED));
        assertDoesNotThrow(() -> OrderStateMachine.assertSubmittable(OrderStatus.DECLINED));
        assertThrows(InvalidOrderStateException.class,
                () -> OrderStateMachine.assertSubmittable(OrderStatus.AWAITING_APPROVAL));
    }
}
