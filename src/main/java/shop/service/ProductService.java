package shop.service;

import shop.model.*;
import static shop.model.Domain.*;
import java.util.*;
import java.time.Instant;

public final class ProductService {
    private final Shop shop;
    ProductService(Shop shop){this.shop=shop;}
    public List<Category> categories(){return List.copyOf(shop.categories.values());}
    public record Filter(String query,UUID category,Money min,Money max,String brand,Integer minRating,boolean inStock,Sort sort){
        public Filter {
            query=query==null?"":query.trim();require(query.length()<=100,"Search maximum 100 characters");
            if(min!=null && max!=null)require(min.amount().compareTo(max.amount())<=0,"Minimum exceeds maximum");
            if(minRating!=null)new RatingValue(minRating);
            if(sort==null)sort=Sort.NEWEST;
        }
        public static Filter all(){return new Filter("",null,null,null,null,null,false,Sort.NEWEST);}
    }
    public List<Product> search(Filter f){
        if(f.category()!=null)shop.category(f.category());
        Comparator<Product> comparator=switch(f.sort()){
            case PRICE_ASC -> Comparator.comparing(p->p.price().amount());
            case PRICE_DESC -> Comparator.<Product,java.math.BigDecimal>comparing(p->p.price().amount()).reversed();
            case NEWEST -> Comparator.comparing(Product::createdAt).reversed();
            case MOST_POPULAR -> Comparator.comparingLong((Product p)->sold(p.id())).reversed();
            case HIGHEST_RATED -> Comparator.comparingDouble((Product p)->average(p.id())).reversed();
        };
        return shop.products.values().stream().filter(Product::active)
            .filter(p->(p.name()+" "+p.description()).toLowerCase(Locale.ROOT).contains(f.query().toLowerCase(Locale.ROOT)))
            .filter(p->f.category()==null || p.category().id().equals(f.category()))
            .filter(p->f.min()==null || p.price().amount().compareTo(f.min().amount())>=0)
            .filter(p->f.max()==null || p.price().amount().compareTo(f.max().amount())<=0)
            .filter(p->f.brand()==null || f.brand().isBlank() || p.brand().equalsIgnoreCase(f.brand()))
            .filter(p->f.minRating()==null || average(p.id())>=f.minRating())
            .filter(p->!f.inStock() || p.stock()>0).sorted(comparator.thenComparing(p->p.id().toString())).toList();
    }
    public Product details(UUID id){return shop.product(id);}
    public Product create(String name,String description,String brand,String image,Money price,int stock,UUID category){
        User actor=shop.manager();Product p=new Product(name,description,brand,image,price,stock,shop.category(category));shop.products.put(p.id(),p);
        if(stock>0)recordStock(p,actor.id(),stock,"Initial stock");return p;
    }
    public void update(UUID id,String name,String description,String brand,String image,Money price,UUID category){
        shop.manager();shop.product(id).update(name,description,brand,image,price,shop.category(category));
    }
    public void deactivate(UUID id){shop.manager();shop.product(id).deactivate();}
    public List<Product> inventory(){shop.manager();return List.copyOf(shop.products.values());}
    public void changeStock(UUID id,int delta,String reason){User actor=shop.manager();require(delta!=0,"Zero change");String checked=text(reason,"Reason");Product p=shop.product(id);p.changeStock(delta);recordStock(p,actor.id(),delta,checked);}
    void recordStock(Product p,UUID actor,int delta,String reason){shop.inventory.add(new InventoryChange(UUID.randomUUID(),p.id(),actor,delta,p.stock(),reason,Instant.now()));}
    public List<InventoryChange> inventoryHistory(){shop.manager();return List.copyOf(shop.inventory);}
    boolean purchased(UUID user,UUID product){return shop.orders.values().stream().anyMatch(o->o.customerId().equals(user)&&o.status()==OrderStatus.PAID&&o.items().stream().anyMatch(i->i.productId().equals(product)));}
    private long sold(UUID product){return shop.orders.values().stream().filter(o->o.status()==OrderStatus.PAID).flatMap(o->o.items().stream()).filter(i->i.productId().equals(product)).mapToLong(i->i.quantity().value()).sum();}
    public double average(UUID product){shop.product(product);return shop.ratings.values().stream().filter(r->r.productId().equals(product)).mapToInt(r->r.value().value()).average().orElse(0);}
    public void comment(UUID product,String message){User u=shop.current();shop.product(product);require(purchased(u.id(),product),"Buy this product before reviewing");shop.comments.add(new Comment(UUID.randomUUID(),u.id(),product,message,Instant.now()));}
    public void rate(UUID product,int value){User u=shop.current();shop.product(product);require(purchased(u.id(),product),"Buy this product before rating");Rating r=new Rating(u.id(),product,new RatingValue(value));shop.ratings.put(u.id()+":"+product,r);}
    /** Public projection deliberately excludes account identifiers and contact data. */
    public record PublicComment(String text,Instant createdAt){ }
    public List<PublicComment> comments(UUID product){shop.product(product);return shop.comments.stream().filter(c->c.productId().equals(product)).map(c->new PublicComment(c.text(),c.createdAt())).toList();}
}
