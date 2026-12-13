package com.comicverse.store.repository;
import com.comicverse.store.model.CheckoutSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CheckoutSessionRepository extends JpaRepository<CheckoutSession,Long>{
 Optional<CheckoutSession> findByRazorpayOrderId(String orderId);
}
