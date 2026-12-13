package com.comicverse.store.repository;
import com.comicverse.store.model.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface DigitalPurchaseRepository extends JpaRepository<DigitalPurchase,Long>{Optional<DigitalPurchase> findByRazorpayOrderId(String id); List<DigitalPurchase> findByCustomerIdAndStatusOrderByCreatedAtDesc(Long id,String status); Optional<DigitalPurchase> findByCustomerIdAndProductIdAndStatus(Long customerId,Long productId,String status);
 boolean existsByProductId(Long productId);}
