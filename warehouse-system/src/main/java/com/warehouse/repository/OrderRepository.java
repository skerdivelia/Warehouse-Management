package com.warehouse.repository;

import com.warehouse.entity.Order;
import com.warehouse.entity.User;
import com.warehouse.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("SELECT o FROM Order o WHERE o.client = :client ORDER BY COALESCE(o.submittedDate, o.createdDate) DESC")
    List<Order> findByClientOrderByNewestFirst(@Param("client") User client);

    @Query("SELECT o FROM Order o WHERE o.client = :client AND o.status = :status ORDER BY COALESCE(o.submittedDate, o.createdDate) DESC")
    List<Order> findByClientAndStatusOrderByNewestFirst(@Param("client") User client, @Param("status") OrderStatus status);

    @Query("SELECT o FROM Order o ORDER BY COALESCE(o.submittedDate, o.createdDate) DESC")
    List<Order> findAllOrderByNewestFirst();

    @Query("SELECT o FROM Order o WHERE o.status = :status ORDER BY COALESCE(o.submittedDate, o.createdDate) DESC")
    List<Order> findByStatusOrderByNewestFirst(@Param("status") OrderStatus status);

    boolean existsByOrderNumber(String orderNumber);
}
