package com.comicverse.store.model;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="digital_purchases", uniqueConstraints=@UniqueConstraint(columnNames="razorpayOrderId"))
public class DigitalPurchase {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false) private CustomerAccount customer;
 @ManyToOne(optional=false) private Product product;
 @Column(nullable=false,unique=true) private String razorpayOrderId;
 private String razorpayPaymentId;
 @Column(nullable=false) private long amountPaise;
 @Column(nullable=false) private String status="PENDING";
 private LocalDateTime createdAt=LocalDateTime.now(); private LocalDateTime paidAt;
 protected DigitalPurchase(){}
 public DigitalPurchase(CustomerAccount c,Product p,String order,long amount){customer=c;product=p;razorpayOrderId=order;amountPaise=amount;}
 public Long getId(){return id;} public CustomerAccount getCustomer(){return customer;} public Product getProduct(){return product;} public String getRazorpayOrderId(){return razorpayOrderId;} public String getRazorpayPaymentId(){return razorpayPaymentId;} public long getAmountPaise(){return amountPaise;} public String getStatus(){return status;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getPaidAt(){return paidAt;}
 public void markPaid(String payment){status="PAID";razorpayPaymentId=payment;paidAt=LocalDateTime.now();}
}
