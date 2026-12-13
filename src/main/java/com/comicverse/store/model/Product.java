package com.comicverse.store.model;
import jakarta.persistence.*; import com.fasterxml.jackson.annotation.JsonIgnore;
@Entity @Table(name="products") public class Product {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String title,author,category,coverText;
 @Column(nullable=false) private double price;
 @Column(nullable=false) private int stock;
 private String pdfPath, epubPath, coverImagePath;
 private String seriesName;
 private Integer seriesNumber;
 protected Product(){}
 public Product(String t,String a,double p,String c,int s,String cover){title=t;author=a;price=p;category=c;stock=s;coverText=cover;}
 public Long getId(){return id;} public boolean isPdfAvailable(){return pdfPath!=null&&!pdfPath.isBlank();} public boolean isEpubAvailable(){return epubPath!=null&&!epubPath.isBlank();} public String getCoverImageUrl(){return coverImagePath==null||coverImagePath.isBlank()?null:"/api/covers/"+id;} public String getSeriesName(){return seriesName;} public Integer getSeriesNumber(){return seriesNumber;} public String getTitle(){return title;} public String getAuthor(){return author;} public String getCategory(){return category;} public String getCoverText(){return coverText;} public double getPrice(){return price;} public int getStock(){return stock;} @JsonIgnore public String getPdfPath(){return pdfPath;} @JsonIgnore public String getEpubPath(){return epubPath;}
 public void setSeriesName(String v){seriesName=v;} public void setSeriesNumber(Integer v){seriesNumber=v;} public void setCoverImagePath(String v){coverImagePath=v;} @JsonIgnore public String getCoverImagePath(){return coverImagePath;} public void setTitle(String v){title=v;} public void setAuthor(String v){author=v;} public void setCategory(String v){category=v;} public void setCoverText(String v){coverText=v;} public void setPrice(double v){price=v;} public void setStock(int v){stock=v;} public void setPdfPath(String v){pdfPath=v;} public void setEpubPath(String v){epubPath=v;}
 public void reduceStock(int q){stock-=q;}
}
