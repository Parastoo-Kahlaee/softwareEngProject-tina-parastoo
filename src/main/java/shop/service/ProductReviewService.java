package shop.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import shop.model.Comment;
import shop.model.OrderStatus;
import shop.model.Rating;
import shop.model.RatingValue;
import shop.model.User;
import static shop.model.Domain.require;

/** Owns purchase eligibility, review submission and public review projections. */
final class ProductReviewService {
    private final Shop shop;

    ProductReviewService(Shop shop) {
        this.shop = shop;
    }

    private boolean purchased(UUID user, UUID product) {
        return shop.orders.values().stream().anyMatch(order ->
            order.customerId().equals(user) && order.status() == OrderStatus.PAID
                && order.items().stream().anyMatch(item -> item.productId().equals(product)));
    }

    private User eligibleBuyer(UUID product, String message) {
        User user = shop.current();
        shop.product(product);
        require(purchased(user.id(), product), message);
        return user;
    }

    void comment(UUID product, String message) {
        User buyer = eligibleBuyer(product, "Buy this product before reviewing");
        shop.comments.add(new Comment(UUID.randomUUID(), buyer.id(), product, message, Instant.now()));
    }

    void rate(UUID product, int value) {
        User buyer = eligibleBuyer(product, "Buy this product before rating");
        Rating rating = new Rating(buyer.id(), product, new RatingValue(value));
        shop.ratings.put(buyer.id() + ":" + product, rating);
    }

    double average(UUID product) {
        shop.product(product);
        return shop.ratings.values().stream().filter(rating -> rating.productId().equals(product))
            .mapToInt(rating -> rating.value().value()).average().orElse(0);
    }

    List<ProductService.PublicComment> comments(UUID product) {
        shop.product(product);
        return shop.comments.stream().filter(comment -> comment.productId().equals(product))
            .map(comment -> new ProductService.PublicComment(comment.text(), comment.createdAt())).toList();
    }
}
