package com.comicverse.store.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="store_orders")
public class StoreOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private String customerName,phone,address,status="NEW";
 private double total;
 private LocalDateTime createdAt=LocalDateTime.now();
 @Column(length=2000) private String itemsSummary;
 protected StoreOrder(){}
 public StoreOrder(String n,String p,String a,double t,String items){customerName=n;phone=p;address=a;total=t;itemsSummary=items;}
 public Long getId(){return id;} public String getCustomerName(){return customerName;} public String getPhone(){return phone;} public String getAddress(){return address;} public String getStatus(){return status;} public double getTotal(){return total;} public LocalDateTime getCreatedAt(){return createdAt;} public String getItemsSummary(){return itemsSummary;}
}