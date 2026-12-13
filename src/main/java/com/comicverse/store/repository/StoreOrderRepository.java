package com.comicverse.store.repository;
import com.comicverse.store.model.StoreOrder;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StoreOrderRepository extends JpaRepository<StoreOrder,Long>{}