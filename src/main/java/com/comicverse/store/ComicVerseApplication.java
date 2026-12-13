package com.comicverse.store;
import com.comicverse.store.model.Product;
import com.comicverse.store.repository.ProductRepository;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
@SpringBootApplication
public class ComicVerseApplication {
 public static void main(String[] args){SpringApplication.run(ComicVerseApplication.class,args);}
 @Bean CommandLineRunner seed(ProductRepository r){return args->{if(r.count()==0){
 r.save(new Product("The Amazing Spider-Man","Marvel sample",299,"Superhero",12,"SPIDER-MAN"));
 r.save(new Product("Dragon Realm","Sample manga",249,"Manga",8,"DRAGON REALM"));
 r.save(new Product("The Emerald Kingdom","Sample edition",349,"Fantasy",5,"EMERALD KINGDOM"));
 r.save(new Product("Classic Detective","Vintage collection",199,"Classic",15,"DETECTIVE"));
 }};}
}