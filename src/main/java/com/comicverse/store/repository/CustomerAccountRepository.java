package com.comicverse.store.repository;
import com.comicverse.store.model.CustomerAccount; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface CustomerAccountRepository extends JpaRepository<CustomerAccount,Long>{Optional<CustomerAccount> findByEmailIgnoreCase(String email);}
