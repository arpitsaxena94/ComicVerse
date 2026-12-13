package com.comicverse.store.model;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="customer_accounts", uniqueConstraints=@UniqueConstraint(columnNames="email"))
public class CustomerAccount {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false,unique=true) private String email;
 @Column(nullable=false) private String passwordHash;
 private LocalDateTime createdAt=LocalDateTime.now();
 protected CustomerAccount(){}
 public CustomerAccount(String n,String e,String p){name=n;email=e;passwordHash=p;}
 public Long getId(){return id;} public String getName(){return name;} public String getEmail(){return email;} public String getPasswordHash(){return passwordHash;}
}
