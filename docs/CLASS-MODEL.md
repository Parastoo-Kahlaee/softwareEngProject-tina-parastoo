# مدل کلاس‌های فروشگاه آنلاین

## ۱. هدف و دامنه
سیستم برای ثبت‌نام و ورود، مدیریت پروفایل و آدرس، مشاهده و جست‌وجوی محصول، سبد خرید، ثبت سفارش، پرداخت، نظر و امتیاز و مدیریت محصولات و موجودی طراحی شده است. مدیر و مشتری هر دو از نوع `User` هستند و با `Role` تفکیک می‌شوند.

## ۲. راهنمای خواندن مدل
- نام بسته‌ها، انواع، فیلدها، پارامترها و متدهای صریحاً تعریف‌شده از سورس پروژه استخراج شده‌اند؛ بدنهٔ متدها حذف شده است.
- بلوک‌های زیر **نمای امضا و ساختار** هستند، نه کد قابل کامپایل. سازنده‌های فشردهٔ record برای خوانایی با امضای کاملِ سازندهٔ canonical نمایش داده شده‌اند؛ نام و نوع پارامترها همان مؤلفه‌های سرآیند record هستند.
- `public` دسترسی عمومی، `private` خصوصی و نبود این دو، دسترسی در سطح بسته است. `final` برای فیلد به معنی ثابت‌بودن ارجاع است، نه لزوماً تغییرناپذیری محتوای مجموعه.
- در recordها هر مؤلفه یک فیلد `private final` و یک accessor عمومی هم‌نام دارد؛ برای نمونه، `record Quantity(int value)` دارای `value(): int` است. سازندهٔ canonical و متدهای `equals`، `hashCode` و `toString` طبق Java تولید می‌شوند، مگر صریحاً بازنویسی شده باشند.
- انواع داخل سرویس‌ها، نوع تو‌در‌تو هستند و کلاس مستقل سطح بسته محسوب نمی‌شوند.
- مقداردهی اولیهٔ فیلدها در این نمایش حفظ شده است. متغیرهای محلیِ داخل بدنهٔ عملیات، عضو کلاس نیستند و در مدل کلاس نمایش داده نمی‌شوند.

## ۳. معماری
```text
Main → ShopCli → UserService / ProductService / OrderService → Model
                          ↕
                         Shop
```
ورودی و خروجی در `ShopCli` است. سرویس‌ها قواعد کاربردی و مجوزها را بررسی می‌کنند. `Shop` داده‌ها را در حافظه نگه می‌دارد؛ لایهٔ Repository یا پایگاه دادهٔ مستقلی وجود ندارد.

## ۴. مدل دقیق انواع

### ۴ـ1. `Address`

**بسته:** `shop.model`  
**مسئولیت:** اطلاعات تغییرناپذیر آدرس؛ ویرایش با نمونهٔ جدید.

```java
public record Address(UUID id, String recipient, String phone, String country, String city, String street, String postalCode, String title, boolean defaultAddress) {
    public Address(UUID id, String recipient, String phone, String country, String city, String street, String postalCode, String title, boolean defaultAddress);
    public Address withDefault(boolean value);
}
```

### ۴ـ2. `Category`

**بسته:** `shop.model`  
**مسئولیت:** اطلاعات دسته‌بندی محصول.

```java
public record Category(UUID id, String name, boolean active) {
    public Category(UUID id, String name, boolean active);
}
```

### ۴ـ3. `Comment`

**بسته:** `shop.model`  
**مسئولیت:** نظر مشتری دربارهٔ محصول.

```java
public record Comment(UUID id,UUID userId,UUID productId,String text,Instant createdAt) {
    public Comment(UUID id,UUID userId,UUID productId,String text,Instant createdAt);
}
```

### ۴ـ4. `Domain`

**بسته:** `shop.model`  
**مسئولیت:** توابع کمکی مشترک برای اعتبارسنجی.

```java
public final class Domain {
    private Domain();
    public static void require(boolean condition, String message);
    public static String text(String value, String name);
}
```

### ۴ـ5. `InventoryChange`

**بسته:** `shop.model`  
**مسئولیت:** سابقهٔ تغییر موجودی محصول.

```java
public record InventoryChange(UUID id,UUID productId,UUID actorId,int delta,int stockAfter,String reason,Instant createdAt) {
}
```

### ۴ـ6. `Money`

**بسته:** `shop.model`  
**مسئولیت:** مبلغ غیرمنفی به تومان با BigDecimal.

```java
public record Money(BigDecimal amount) {
    public Money(BigDecimal amount);
    public static Money of(String value);
    public Money add(Money other);
    public Money times(int count);
    @Override public String toString();
}
```

### ۴ـ7. `Order`

**بسته:** `shop.model`  
**مسئولیت:** سفارش مشتری، اقلام و آدرس ثابت زمان ثبت سفارش.

```java
public final class Order {
    private final UUID id=UUID.randomUUID(), customerId;
    private final List<OrderItem> items;
    private final Address shippingAddress;
    private final Money total;
    private final Instant createdAt=Instant.now();
    private OrderStatus status=OrderStatus.UNPAID;
    public Order(UUID customerId,List<OrderItem> items,Address address);
    public UUID id();
    public UUID customerId();
    public List<OrderItem> items();
    public Address shippingAddress();
    public Money total();
    public Instant createdAt();
    public OrderStatus status();
    public void markPaid();
    @Override public String toString();
}
```

### ۴ـ8. `OrderItem`

**بسته:** `shop.model`  
**مسئولیت:** اطلاعات ثابت یک قلم سفارش و محاسبهٔ مبلغ آن.

```java
public record OrderItem(UUID productId,String name,Money unitPrice,Quantity quantity) {
    public Money subtotal();
}
```

### ۴ـ9. `OrderStatus`

**بسته:** `shop.model`  
**مسئولیت:** وضعیت سفارش.

```java
public enum OrderStatus { UNPAID, PAID }
```

### ۴ـ10. `Payment`

**بسته:** `shop.model`  
**مسئولیت:** اطلاعات و نتیجهٔ یک تلاش پرداخت.

```java
public final class Payment {
    private final UUID id=UUID.randomUUID(),orderId;
    private final Money amount;
    private PaymentStatus status=PaymentStatus.PENDING;
    private String reference="";
    public Payment(UUID orderId,Money amount);
    public UUID id();
    public UUID orderId();
    public Money amount();
    public PaymentStatus status();
    public void finish(boolean success,String reference);
    @Override public String toString();
}
```

### ۴ـ11. `PaymentStatus`

**بسته:** `shop.model`  
**مسئولیت:** وضعیت پرداخت.

```java
public enum PaymentStatus { PENDING, SUCCESS, FAILED }
```

### ۴ـ12. `Product`

**بسته:** `shop.model`  
**مسئولیت:** مشخصات، موجودی و وضعیت فعال‌بودن محصول.

```java
public final class Product {
    private final UUID id=UUID.randomUUID();
    private final Instant createdAt=Instant.now();
    private String name,description,brand,image;
    private Money price;
    private Category category;
    private int stock;
    private boolean active=true;
    public Product(String name,String description,String brand,String image,Money price,int stock,Category category);
    public void update(String name,String description,String brand,String image,Money price,Category category);
    public UUID id();
    public String name();
    public String description();
    public String brand();
    public String image();
    public Money price();
    public int stock();
    public Category category();
    public boolean active();
    public Instant createdAt();
    public void changeStock(int delta);
    public void deactivate();
    @Override public String toString();
}
```

### ۴ـ13. `Quantity`

**بسته:** `shop.model`  
**مسئولیت:** تعداد مثبت اقلام.

```java
public record Quantity(int value) {
    public Quantity(int value);
}
```

### ۴ـ14. `Rating`

**بسته:** `shop.model`  
**مسئولیت:** رأی کاربر برای محصول با هویت مرکب کاربر و محصول.

```java
public record Rating(UUID userId,UUID productId,RatingValue value) {
}
```

### ۴ـ15. `RatingValue`

**بسته:** `shop.model`  
**مسئولیت:** مقدار امتیاز در بازهٔ ۱ تا ۵.

```java
public record RatingValue(int value) {
    public RatingValue(int value);
}
```

### ۴ـ16. `Role`

**بسته:** `shop.model`  
**مسئولیت:** نقش کاربر.

```java
public enum Role { CUSTOMER, MANAGER }
```

### ۴ـ17. `Sort`

**بسته:** `shop.model`  
**مسئولیت:** روش مرتب‌سازی محصولات.

```java
public enum Sort { PRICE_ASC, PRICE_DESC, NEWEST, MOST_POPULAR, HIGHEST_RATED }
```

### ۴ـ18. `User`

**بسته:** `shop.model`  
**مسئولیت:** اطلاعات حساب، نقش، آدرس‌ها و سبد داخلی کاربر.

```java
public final class User {
    private final UUID id = UUID.randomUUID();
    private final Role role;
    private String contact, name, passwordHash;
    private final Map<UUID,Address> addresses = new LinkedHashMap<>();
    private final Map<UUID,Integer> cart = new LinkedHashMap<>();
    public User(String contact,String name,String hash,Role role);
    public UUID id();
    public Role role();
    public String contact();
    public String name();
    public boolean matchesHash(String hash);
    public void changeHash(String hash);
    public void profile(String contact,String name);
    public List<Address> addresses();
    public Address address(UUID id);
    public void saveAddress(Address a);
    public void removeAddress(UUID id);
    public Map<UUID,Integer> cart();
    public void setCartQuantity(UUID product,int quantity);
    public void removeCartItem(UUID id);
    public void clearCart();
    @Override public String toString();
}
```

### ۴ـ19. `OrderService`

**بسته:** `shop.service`  
**مسئولیت:** عملیات سبد خرید، سفارش و پرداخت و قرارداد درگاه.

```java
public final class OrderService {
    private final Shop shop;
    private final Set<String> usedReferences=new HashSet<>();
    private final PaymentGateway gateway;
    OrderService(Shop shop);
    public OrderService(Shop shop,PaymentGateway gateway);
    public record CartLine(UUID productId,String name,Money unitPrice,int quantity,Money subtotal) {
    }
    public record CartView(List<CartLine> items,Money total) {
        public CartView(List<CartLine> items,Money total);
    }
    private void check(Product p,int quantity);
    public void add(UUID product,int count);
    public void changeQuantity(UUID product,int count);
    public void remove(UUID product);
    public void clear();
    public CartView cart();
    public Order checkout(UUID address);
    public List<Order> orders();
    public Order details(UUID id);
    public interface PaymentGateway {
        Receipt charge(UUID paymentId,Money amount,boolean simulateSuccess);
    }
    public record Receipt(boolean verified,Money amount,String reference) {
    }
    public static final class SimulatedGateway implements PaymentGateway {
        @Override public Receipt charge(UUID paymentId,Money amount,boolean simulateSuccess);
    }
    public synchronized Payment pay(UUID orderId,boolean simulateSuccess);
    public List<Order> allOrders(OrderStatus status);
    public Order managerDetails(UUID id);
    public List<Payment> payments(UUID order);
}
```

### ۴ـ20. `ProductService`

**بسته:** `shop.service`  
**مسئولیت:** جست‌وجو و مدیریت محصول، موجودی، نظر و امتیاز.

```java
public final class ProductService {
    private final Shop shop;
    ProductService(Shop shop);
    public List<Category> categories();
    public record Filter(String query,UUID category,Money min,Money max,String brand,Integer minRating,boolean inStock,Sort sort) {
        public Filter(String query,UUID category,Money min,Money max,String brand,Integer minRating,boolean inStock,Sort sort);
        public static Filter all();
    }
    public List<Product> search(Filter f);
    public Product details(UUID id);
    public Product create(String name,String description,String brand,String image,Money price,int stock,UUID category);
    public void update(UUID id,String name,String description,String brand,String image,Money price,UUID category);
    public void deactivate(UUID id);
    public List<Product> inventory();
    public void changeStock(UUID id,int delta,String reason);
    void recordStock(Product p,UUID actor,int delta,String reason);
    public List<InventoryChange> inventoryHistory();
    boolean purchased(UUID user,UUID product);
    private long sold(UUID product);
    public double average(UUID product);
    public void comment(UUID product,String message);
    public void rate(UUID product,int value);
    public record PublicComment(String text,Instant createdAt) {
    }
    public List<PublicComment> comments(UUID product);
}
```

### ۴ـ21. `Shop`

**بسته:** `shop.service`  
**مسئولیت:** وضعیت مشترک در حافظه، نشست جاری و دسترسی به سرویس‌ها.

```java
public final class Shop {
    final Map<UUID,User> users = new LinkedHashMap<>();
    final Map<UUID,Product> products = new LinkedHashMap<>();
    final Map<UUID,Category> categories = new LinkedHashMap<>();
    final Map<UUID,Order> orders = new LinkedHashMap<>();
    final List<Payment> payments = new ArrayList<>();
    final List<Comment> comments = new ArrayList<>();
    final Map<String,Rating> ratings = new LinkedHashMap<>();
    final List<InventoryChange> inventory = new ArrayList<>();
    UUID currentUser;
    public final UserService usersService = new UserService(this);
    public final ProductService productsService = new ProductService(this);
    public final OrderService ordersService = new OrderService(this);
    public Shop();
    User current();
    User manager();
    Product product(UUID id);
    Category category(UUID id);
    Order ownOrder(UUID id);
}
```

### ۴ـ22. `UserService`

**بسته:** `shop.service`  
**مسئولیت:** عملیات حساب، ورود، بازیابی رمز، پروفایل و آدرس.

```java
public final class UserService {
    private final Shop shop;
    private final Map<String,Reset> resets=new HashMap<>();
    private record Reset(UUID userId,Instant expires) {
    }
    UserService(Shop shop);
    void seedManager();
    private String contact(String value);
    private void unique(String value,UUID except);
    private static String hash(String password);
    private static String derive(String password,byte[] salt);
    private boolean validPassword(User u,String password);
    private final Map<UUID,String> encoded = new HashMap<>();
    private boolean shopPasswordMatches(User u,String password);
    public User register(String contact,String name,String password);
    public User login(String contact,String password);
    public void logout();
    public User profile();
    public void updateProfile(String contact,String name);
    public String requestReset(String contact);
    public void resetPassword(String token,String password);
    public List<Address> addresses();
    public Address saveAddress(UUID id,String recipient,String phone,String country,String city,String street,String postal,String title,boolean defaultAddress);
    public void deleteAddress(UUID id);
    public List<User> allUsers();
}
```

### ۴ـ23. `ShopCli`

**بسته:** `shop.cli`  
**مسئولیت:** دریافت ورودی و نمایش خروجی؛ فراخوانی سرویس‌ها.

```java
public final class ShopCli {
    private final Shop shop;
    private final Scanner input;
    private final PrintStream out;
    public ShopCli(Shop shop,InputStream input,PrintStream out);
    public void run();
    private void menu();
    private String ask(String prompt);
    private int number(String prompt);
    private UUID id(String prompt);
    private boolean yes(String prompt);
    private String secret(String prompt);
    private void list(Collection<?> values);
    private void execute(String c);
    private void reset();
    private void addresses();
    private void productDetail(UUID id);
    private void showCart();
    private void showOrder(Order o);
    private void filter();
    private void editProduct(boolean edit);
}
```

### ۴ـ24. `Main`

**بسته:** `shop`  
**مسئولیت:** نقطهٔ شروع برنامه و راه‌اندازی رابط کنسولی.

```java
public final class Main {
    private Main();
    public static void main(String[] args);
}
```

## ۵. روابط و چندگانگی
| مبدأ | مقصد | رابطه |
|---|---|---|
| User | Address | یک کاربر صفر تا چند آدرس در `addresses` نگه می‌دارد. |
| User | Product | `cart` نگاشت شناسهٔ محصول به تعداد است؛ سبد، کلاس مستقل ندارد. |
| Product | Category | هر محصول یک دسته دارد؛ هر دسته می‌تواند چند محصول داشته باشد. |
| Order | User | هر سفارش یک مشتری دارد؛ ارجاع با `customerId` است. |
| Order | OrderItem | ترکیب: هر سفارش یک یا چند قلم تغییرناپذیر دارد. |
| OrderItem | Product | ارجاع با `productId`؛ نام و قیمت نیز در قلم ذخیره می‌شوند. |
| Order | Address | هر سفارش یک `shippingAddress` تغییرناپذیر را به‌عنوان snapshot نگه می‌دارد. |
| Payment | Order | هر پرداخت متعلق به یک سفارش است؛ هر سفارش صفر تا چند تلاش پرداخت دارد. |
| Comment | User و Product | هر نظر به یک کاربر و یک محصول با شناسه مرتبط است. |
| Rating | User و Product | حداکثر یک رأی برای هر زوج کاربر و محصول؛ رأی جدید جایگزین می‌شود. |
| InventoryChange | Product و User | محصول و عامل تغییر با شناسه ثبت می‌شوند. |
| Shop | داده‌ها و سرویس‌ها | مالک مجموعه‌های درون‌حافظه‌ای و نگهدارندهٔ سرویس‌ها است. |
| سرویس‌ها | Shop | هر سرویس یک ارجاع به Shop دارد. |
| OrderService | PaymentGateway | وابستگی به قرارداد درگاه؛ SimulatedGateway آن را پیاده‌سازی می‌کند. |

جهت نگهداری ارجاع را باید مطابق فیلدها رسم کرد؛ برای نمونه، وجود `customerId` در `Order` به معنی وجود فهرست سفارش‌ها در `User` نیست.

## ۶. قواعد و قراردادهای اصلی
### حساب و دسترسی
- ایمیل یا موبایل در سرویس اعتبارسنجی و از نظر یکتایی بررسی می‌شود.
- رمز حداقل ۸ کاراکتر دارد و با PBKDF2-HMAC-SHA256، salt تصادفی و ۱۲۰هزار تکرار هش می‌شود.
- ثبت‌نام عمومی فقط `CUSTOMER` می‌سازد. عملیات مدیریتی با نقش `MANAGER` کنترل می‌شود.
- `Shop.current()` ورود، `Shop.manager()` نقش و `Shop.ownOrder()` مالکیت سفارش را کنترل می‌کند.
- بازیابی رمز شبیه‌سازی‌شده است؛ توکن ۱۰ دقیقه اعتبار دارد و یک‌بارمصرف است.

### محصول و سبد
- مبلغ غیرمنفی، موجودی غیرمنفی و تعداد قلم مثبت است.
- فهرست جست‌وجو فقط محصولات فعال را برمی‌گرداند؛ `deactivate()` حذف فیزیکی نمی‌کند.
- جست‌وجو حداکثر ۱۰۰ کاراکتر است؛ فیلترها قابلیت ترکیب دارند.
- محبوبیت بر پایهٔ تعداد فروش در سفارش‌های پرداخت‌شده محاسبه می‌شود.
- افزودن و تغییر تعداد سبد، فعال‌بودن محصول و موجودی کافی را بررسی می‌کند.

### سفارش و پرداخت
- `checkout(UUID address)` به سبد غیرخالی و آدرس متعلق به کاربر نیاز دارد.
- هنگام سفارش، نام، قیمت، تعداد و آدرس ثبت می‌شوند؛ مبلغ کل از جمع اقلام به دست می‌آید.
- ثبت سفارش وضعیت `UNPAID` دارد و سبد را خالی می‌کند؛ موجودی را رزرو یا کم نمی‌کند.
- `pay` مبلغ را از سفارش می‌گیرد. پاسخ درگاه باید تأییدشده، دارای مبلغ برابر و مرجع غیرخالی و استفاده‌نشده باشد.
- شکست پرداخت: `PaymentStatus.FAILED`، بدون پرداخت‌شدن سفارش و بدون کاهش موجودی.
- موفقیت: بررسی مجدد موجودی، کاهش موجودی، ثبت سابقه، `PaymentStatus.SUCCESS` و `OrderStatus.PAID`.
- برنامه برای CLI تک‌ریسمانی طراحی شده است؛ این ساختار جایگزین تراکنش پایگاه داده در محیط چندکاربره نیست.

### نظر و امتیاز
- ثبت نظر و امتیاز فقط برای کاربر دارای خرید پرداخت‌شدهٔ همان محصول مجاز است.
- نظر غیرخالی و حداکثر ۱۰۰۰ کاراکتر؛ امتیاز بین ۱ تا ۵ است.
- `PublicComment` تنها متن و زمان را برای نمایش عمومی ارائه می‌کند.

## ۷. نکات تطابق با پیاده‌سازی
۱. کلاس‌های `Customer`، `Manager`، `ShoppingCart`، `CartItem` و `ShippingAddress` در کد وجود ندارند و نباید به‌عنوان کلاس پیاده‌سازی‌شده به نمودار افزوده شوند.
۲. `CartLine` و `CartView` خروجی نمایشی سبد هستند؛ جایگزین ساختار داخلی `User.cart` نیستند.
۳. `Filter` و `PublicComment` داخل `ProductService` و انواع درگاه و سبد داخل `OrderService` قرار دارند. `Reset` نوع خصوصی داخل `UserService` است.
۴. مدل حاضر ساختار کد را توصیف می‌کند؛ موفقیت کامپایل یا آزمون‌ها از آن نتیجه نمی‌شود. اجرای پروژه در محیط دارای JDK همچنان باید بررسی شود.
