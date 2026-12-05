package shop.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static shop.model.Domain.*;

public final class Product {
    private final UUID id=UUID.randomUUID();
    private final Instant createdAt=Instant.now();
    private String name,description,brand,image;
    private Money price;
    private Category category;
    private int stock;
    private boolean active=true;
    public Product(String name,String description,String brand,String image,Money price,int stock,Category category) {
        update(name,description,brand,image,price,category); require(stock>=0,"Negative stock"); this.stock=stock;
    }
    public void update(String name,String description,String brand,String image,Money price,Category category) {
        String checkedName=text(name,"Product name");
        String checkedBrand=text(brand,"Brand");
        Objects.requireNonNull(price); Objects.requireNonNull(category);
        Objects.requireNonNull(description); Objects.requireNonNull(image);
        this.name=checkedName; this.description=description; this.brand=checkedBrand;
        this.image=image; this.price=price; this.category=category;
    }
    public UUID id(){return id;} public String name(){return name;} public String description(){return description;}
    public String brand(){return brand;} public String image(){return image;} public Money price(){return price;}
    public int stock(){return stock;} public Category category(){return category;} public boolean active(){return active;}
    public Instant createdAt(){return createdAt;}
    public void changeStock(int delta){long next=(long)stock+delta;require(next>=0 && next<=Integer.MAX_VALUE,"Invalid resulting stock");stock=(int)next;}
    public void deactivate(){active=false;}
    @Override public String toString(){return id+" | "+name+" | "+price+" | stock="+stock+" | active="+active;}
}
