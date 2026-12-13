package com.comicverse.store.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="checkout_sessions", uniqueConstraints=@UniqueConstraint(columnNames="razorpayOrderId"))
public class CheckoutSession {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) private CustomerAccount customer;
 @Column(nullable=false,unique=true) private String razorpayOrderId;
 @Column(nullable=false,length=4000) private String productIds;
 @Column(nullable=false) private long amountPaise;
 @Column(nullable=false) private String status="PENDING";
 private String razorpayPaymentId;
 private LocalDateTime createdAt=LocalDateTime.now();
 protected CheckoutSession(){}
 public CheckoutSession(CustomerAccount c,String order,String ids,long amount){customer=c;razorpayOrderId=order;productIds=ids;amountPaise=amount;}
 public Long getId(){return id;} public CustomerAccount getCustomer(){return customer;}
 public String getRazorpayOrderId(){return razorpayOrderId;} public String getProductIds(){return productIds;}
 public long getAmountPaise(){return amountPaise;} public String getStatus(){return status;}
 public void markPaid(String payment){status="PAID";razorpayPaymentId=payment;}
}
