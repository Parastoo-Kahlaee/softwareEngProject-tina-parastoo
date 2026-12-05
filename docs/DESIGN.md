# مدل دامنه و قرارداد طراحی

## لایه‌ها

```text
Main -> ShopCli -> UserService / ProductService / OrderService -> Model
                              |
                       Shop (in-memory state)
```

مدل به Service و CLI وابسته نیست. ورودی/خروجی فقط در CLI انجام می‌شود. `Main` وابستگی‌ها را راه‌اندازی می‌کند. `Shop` داده و سرویس‌ها را در حافظه نگه می‌دارد؛ لایهٔ دیتابیس یا Repository جدا ساخته نشده است.

## تفکیک مفاهیم

- Entity: `User`, `Product`, `Category`, `Address`, `Order`, `Payment`, `Comment`, `InventoryChange`؛ هویت با UUID.
- `Rating`: رأی کاربر به محصول، هویت مرکب `(userId, productId)`.
- Value Object: `Money`, `Quantity`, `RatingValue`, `OrderItem`.
- Enum: `Role`, `OrderStatus`, `PaymentStatus`, `Sort`.
- Projection/DTO: `CartLine`, `CartView`, `PublicComment`؛ برای خروجی امن و ثابت.
- `Address` یک Entity تغییرناپذیر است؛ ویرایش، نمونهٔ تازه با همان UUID می‌سازد. `Order` همان نمونهٔ ثابت را برای آدرس ارسال نگه می‌دارد؛ بنابراین کلاس تکراری `ShippingAddress` ضروری نیست.
- سبد، جزء داخلی User به صورت `Map<UUID,Integer>` است و هویت مستقل ندارد. کلاس‌های پیشنهادی `ShoppingCart` و `CartItem` با همین جزء داخلی و DTO خروجی جایگزین شده‌اند. عملیات سبد در `OrderService` است.
- موجودی با `int` غیرمنفی است؛ تعداد آیتم سفارش با `Quantity` مثبت. برای جلوگیری از سرریز جمع موجودی/سبد، محاسبهٔ میانی `long` است.

## روابط، چندگانگی و جهت

```mermaid
classDiagram
    User "1" *-- "0..*" Address : addresses
    User "1" *-- "1" Cart : internal productId→quantity map
    Cart "1" --> "0..*" Product : productId
    Product "0..*" --> "1" Category
    User "1" <-- "0..*" Order : customerId
    Order "1" *-- "1..*" OrderItem
    OrderItem "0..*" --> "1" Product : productId plus snapshot
    Order "1" *-- "1" Address : immutable shipping snapshot
    Order "1" <-- "0..*" Payment : orderId
    Product "1" <-- "0..*" Comment : productId
    User "1" <-- "0..*" Comment : userId
    Product "1" <-- "0..*" Rating : productId
    User "1" <-- "0..*" Rating : userId
    Product "1" <-- "0..*" InventoryChange : productId
```

`Cart` در نمودار یک مفهوم داخلی است، نه کلاس مستقل Java. پیکان‌ها جهت ارجاع نگهداری‌شده را نشان می‌دهند؛ ارتباط‌های معکوس با جست‌وجو در حافظه محاسبه می‌شوند. محصول به فهرست سفارش‌ها/نظرات وابسته نیست.

## قواعد کلیدی

### ثبت سفارش

1. نشست معتبر و سبد غیرخالی.
2. آدرس متعلق به کاربر جاری.
3. همهٔ محصولات فعال، تعداد مثبت و موجودی کافی.
4. ساخت snapshot نام، قیمت، تعداد و آدرس و جمع مبلغ توسط سیستم.
5. ثبت سفارش UNPAID و خالی‌کردن سبد، بدون کاهش موجودی.

### پرداخت

1. سفارش موجود، متعلق به نشست جاری و UNPAID باشد.
2. تمام موجودی‌ها قبل از فراخوانی درگاه بررسی شوند.
3. Payment جدید با مبلغ خود سفارش ساخته شود.
4. پاسخ درگاه باید verified، مبلغ برابر و مرجع غیرخالی و استفاده‌نشده داشته باشد.
5. شکست یا خطای درگاه: Payment=FAILED، بدون تغییر سفارش/موجودی.
6. موفقیت: بررسی دوبارهٔ همهٔ آیتم‌ها، کاهش موجودی و ثبت audit، Payment=SUCCESS و Order=PAID.
7. در CLI تک‌ریسمانی، اعتبارسنجی تمام آیتم‌ها پیش از تغییر مانع کاهش بخشی موجودی به خاطر کمبود آیتم دیگر است. این جایگزین تراکنش چندکاربره نیست.

### کنترل دسترسی

- `Shop.current`: الزام ورود؛ `Shop.manager`: الزام نقش مدیر.
- ورودی سبد شامل ownerId نیست؛ مالک از نشست جاری استخراج می‌شود.
- جزئیات/پرداخت سفارش مشتری با `ownOrder` کنترل می‌شود.
- مشاهدهٔ تمام سفارش‌ها، مدیریت محصول و انبار فقط از متدهای مدیر.
- شناسهٔ آدرس برای ویرایش، حذف و checkout باید متعلق به کاربر باشد.
- نقش در ثبت‌نام توسط ورودی انتخاب نمی‌شود؛ همهٔ ثبت‌نام‌ها CUSTOMER هستند.
- Model API قابل استفاده برای توسعه‌دهنده است؛ مرز دسترسیِ برنامه Service است و CLI مستقیماً متد تغییر وضعیت مدل را صدا نمی‌زند.

### قرارداد خطا

ورودی نامعتبر یا نقض قانون: `IllegalArgumentException` با پیام قابل‌نمایش. CLI خطا را گرفته و منو را ادامه می‌دهد. پایان ورودی با خروج عادی مدیریت می‌شود. خطای زیرساخت هش رمز `IllegalStateException` است و پنهان نمی‌شود.

## شرح دقیق فیلدها و امضاها

`CLASS-CONTRACTS.md` تعریف واقعی تمام کلاس‌ها، انواع فیلد، ورودی/خروجی متدها و رفتار داخلی را از روی سورس در بر دارد. سازندهٔ canonical، accessorها، `equals/hashCode/toString` در recordها طبق قرارداد Java به‌صورت خودکار ساخته می‌شوند. رفتار `toString` در User عمداً رمز و hash را حذف می‌کند.
