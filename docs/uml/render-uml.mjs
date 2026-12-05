import {writeFileSync} from 'node:fs';
function diagrams(){
 const ink='#20354a',edge='#526d83',blue='#eaf2f8',green='#e5f4ed',white='#ffffff';
 const esc=s=>String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
 const results={}; let a=[],w=1120,h=690;
 function rect(x,y,W,H,fill=white,stroke=edge,rx=0){a.push(`<rect x="${x}" y="${y}" width="${W}" height="${H}" rx="${rx}" fill="${fill}" stroke="${stroke}" stroke-width="1.5"/>`)}
 function txt(x,y,s,size=15,align='start',bold=false,underline=false){a.push(`<text x="${x}" y="${y}" font-size="${size}" text-anchor="${align}" font-weight="${bold?'bold':'normal'}"${underline?' text-decoration="underline"':''} fill="${ink}">${esc(s)}</text>`)}
 function line(p,style='assoc',label='',lx=0,ly=0){const end=style==='dep'?'arrow':style==='real'?'triangle':style==='call'?'arrow':style==='return'?'arrow':'';const start=style==='comp'?'diamond':'';a.push(`<polyline points="${p.map(q=>q.join(',')).join(' ')}" fill="none" stroke="${edge}" stroke-width="1.6"${['dep','real','return'].includes(style)?' stroke-dasharray="6 4"':''}${end?` marker-end="url(#${end})"`:''}${start?' marker-start="url(#diamond)"':''}/>`);if(label)txt(lx,ly,label,13,'middle')}
 function box(x,y,W,H,title,attrs=[],ops=[],kind='class',fill=blue){rect(x,y,W,H,white);rect(x,y,W,kind==='interface'||kind==='record'||kind==='component'||kind==='artifact'?46:32,fill);let head=32;if(['interface','record','component','artifact'].includes(kind)){txt(x+W/2,y+15,`<<${kind}>>`,11,'middle');txt(x+W/2,y+35,title,15,'middle',true);head=46}else txt(x+W/2,y+21,title,15,'middle',true,kind==='object');let yy=y+head+17;for(const t of attrs){txt(x+8,yy,t,13);yy+=17}if(ops.length){line([[x,yy-10],[x+W,yy-10]]);yy+=7;for(const t of ops){txt(x+8,yy,t,13);yy+=17}}}
 function start(title,W=1120,H=690){a=[];w=W;h=H;rect(0,0,w,h,white,'none');txt(22,28,title,21,'start',true)}
 function save(name){results[name]=`<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}" font-family="Arial, sans-serif"><defs><marker id="arrow" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M1 1L11 6L1 11" fill="none" stroke="${edge}" stroke-width="1.5"/></marker><marker id="triangle" viewBox="0 0 14 14" refX="13" refY="7" markerWidth="10" markerHeight="10" orient="auto"><path d="M1 1L13 7L1 13Z" fill="white" stroke="${edge}"/></marker><marker id="diamond" viewBox="0 0 14 12" refX="1" refY="6" markerWidth="9" markerHeight="9" orient="auto"><path d="M1 6L7 1L13 6L7 11Z" fill="${edge}"/></marker></defs>${a.join('')}</svg>\n`}
 start('Class diagram A | Application services',1120,720);
 // Draw relationships behind classifiers, including actual nested gateway contract.
 line([[228,88],[244,88]],'dep');line([[125,125],[125,145],[420,145],[420,130]],'dep','creates Shop',265,139);
 line([[370,88],[390,88]],'assoc');
 line([[470,130],[470,165],[145,165],[145,195]],'comp');line([[515,130],[515,195]],'comp');line([[560,130],[560,165],[835,165],[835,195]],'comp');line([[670,88],[1034,88],[1034,195]],'comp');
 line([[145,313],[145,350]],'assoc','passwordHasher',225,333);
 line([[515,321],[515,350]],'comp');line([[835,313],[835,350]],'comp');
 line([[145,510],[145,450]],'real');line([[835,482],[835,510]],'assoc');
 
 line([[640,249],[680,249],[680,318],[1034,318],[1034,305]],'dep');line([[970,405],[1090,405],[1090,305]],'assoc');
 box(22,48,206,77,'Main',[],['+ main(String[])']);box(244,48,126,82,'ShopCli',[],['+ run()']);box(390,48,280,82,'Shop',['~ currentUser: UUID','~ users, products, orders, etc.']);
 box(22,195,246,118,'UserService',['- shop: Shop','- passwordHasher: PasswordHasher'],['+ login / register / reset']);
 box(390,195,250,126,'ProductService',['- shop: Shop','- reviews: ProductReviewService'],['+ search(Filter): List<Product>','+ comment / rate / average']);
 box(720,195,224,118,'OrderService',['- shop: Shop','- paymentService: PaymentService'],['+ pay / checkout / payments']);
 line([[944,240],[970,240]],'dep');box(970,195,128,110,'InventoryLedger',['- entries: List'],['~ adjustStock(...)','~ history()']);
 box(22,350,246,100,'PasswordHasher',[],['+ hash(String): String','+ matches(String, String): boolean'],'interface',green);
 box(390,350,250,145,'ProductReviewService',['- shop: Shop'],['~ comment(UUID, String)','~ rate(UUID, int)','~ average(UUID): double','~ comments(UUID): List']);
 box(720,350,250,132,'PaymentService',['- gateway: PaymentGateway','- attempts: List<Payment>'],['~ pay(UUID, boolean): Payment','~ history(UUID): List']);
 box(22,510,246,88,'Pbkdf2PasswordHasher',[],['+ hash / matches']);
 box(710,510,260,112,'OrderService.PaymentGateway',[],['+ charge(UUID, Money, boolean)','  : OrderService.Receipt'],'interface',green);
 box(810,640,288,72,'OrderService.SimulatedGateway',[],['+ charge(...)']); // realization rerouted below
 // Fix realization direction: draw from concrete implementation to interface.
 // Remove previously reserved erroneous line, and draw correct one via side route.
 a=a.filter(v=>!v.includes('1030,580 1065,580 1065,520 970,520'));
 line([[954,640],[954,622],[985,622],[985,560],[970,560]],'real');
 box(390,510,250,112,'OrderService.Receipt',['verified: boolean','amount: Money','reference: String'],[],'record');
 // Nested record is the return type of PaymentGateway.
 line([[710,560],[640,560]],'dep');
 txt(22,650,'Solid: reference | filled diamond: owned service | dashed: dependency | hollow triangle: realization',13);
 txt(22,670,'Selected members (signatures abbreviated); ~ denotes package access. Gateway and Receipt are nested in OrderService.',13);
 txt(22,690,'Shop owns shared inventory and payment state; PaymentService uses Shop::ownOrder and Shop::product callbacks.',13);save('class-services');
 start('Class diagram B | Domain model',1120,720);
 line([[240,98],[340,98]],'assoc','0..*',310,88);txt(247,88,'1',12);line([[130,155],[130,220]],'assoc','customerId',81,190);txt(137,169,'1',12);txt(137,214,'0..*',12);line([[240,270],[340,270]],'comp','1..*',310,260);txt(252,287,'1',12);line([[195,220],[195,178],[460,178],[460,155]],'assoc','shippingAddress (1)',325,171);line([[590,270],[760,270]],'assoc','productId',674,259);txt(599,287,'0..*',12);txt(740,287,'1',12);line([[900,220],[900,155]],'assoc','category',953,190);txt(910,170,'1',12);txt(910,214,'0..*',12);line([[130,348],[130,405]],'assoc','orderId',185,378);txt(139,363,'1',12);txt(139,399,'0..*',12);line([[900,330],[900,365],[475,365],[475,405]],'assoc','productId',745,356);line([[960,330],[960,405]],'assoc','productId',1005,369);
 box(22,55,218,100,'User',['id: UUID; role: Role','contact, name: String','cart: Map<UUID,Integer>']);
 box(340,55,250,100,'Address',['id: UUID; city: String','defaultAddress: boolean'],[],'record');box(760,55,320,100,'Category',['id: UUID; name: String','active: boolean'],[],'record');
 box(22,220,218,128,'Order',['customerId: UUID; total: Money','status: OrderStatus','shippingAddress: Address'],['+ markPaid()']);
 box(340,220,250,125,'OrderItem',['productId: UUID; name: String','unitPrice: Money; quantity: Quantity'],['+ subtotal(): Money'],'record');
 box(760,220,320,110,'Product',['id: UUID; price: Money','stock: int; active: boolean'],['+ changeStock(int); deactivate()']);
 box(22,405,218,125,'Payment',['orderId: UUID; amount: Money','status: PaymentStatus','reference: String'],['+ finish(boolean, String)']);
 box(340,405,270,104,'Rating',['userId: UUID; productId: UUID','value: RatingValue'],[],'record');
 box(760,405,320,95,'Comment',['id, userId, productId: UUID','text: String; createdAt: Instant'],[],'record');
 box(760,535,320,118,'InventoryChange',['productId, actorId: UUID','delta, stockAfter: int','reason: String; createdAt: Instant'],[],'record');
 // Remove accidental Comment-to-InventoryChange relation; both refer to Product.
 a=a.filter(v=>!v.includes('900,500 900,535'));line([[1080,275],[1100,275],[1100,590],[1080,590]],'assoc');
 rect(22,565,588,82,'#f8fafc',edge);txt(34,585,'See Class diagram C for value types, enums and nested records.',14,'start',true);txt(34,608,'Money, Quantity, RatingValue, Role, OrderStatus, PaymentStatus, Sort',13);txt(34,628,'Shop stores the domain objects in maps and lists.',13);
 txt(22,676,'UUID-labeled associations are logical ID links, not Java object fields. One product may have many ratings, comments and stock entries.',12);
 txt(22,695,'OrderItem holds price/name snapshots; Order holds an immutable Address value. Rating/Comment userId and InventoryChange actorId link to User.',12);save('class-domain');
 start('Class diagram C | Supporting types and nested records',1120,720);
 box(22,52,345,130,'Money',['amount: BigDecimal'],['+ of(String): Money','+ add(Money): Money','+ times(int): Money'],'record');
 box(385,52,345,90,'Quantity',['value: int (> 0)'],[],'record');box(748,52,350,90,'RatingValue',['value: int (1..5)'],[],'record');
 box(22,185,345,125,'OrderService.CartLine',['productId: UUID; name: String','unitPrice: Money; quantity: int','subtotal: Money'],[],'record');
 box(385,185,345,100,'OrderService.CartView',['items: List<CartLine>','total: Money'],[],'record');
 line([[385,255],[367,255]],'assoc');
 box(748,185,350,100,'UserService.Reset',['userId: UUID','expires: Instant'],[],'record');
 box(22,332,345,148,'ProductService.Filter',['query, brand: String; category: UUID','min, max: Money; minRating: Integer','inStock: boolean; sort: Sort'],['+ all(): Filter'],'record');
 box(385,332,345,105,'ProductService.PublicComment',['text: String','createdAt: Instant'],[],'record');
 box(748,332,350,120,'Domain',['Validation helper'],['+ {static} require(boolean, String)','+ {static} text(String, String): String']);
 box(22,505,250,116,'Role',['CUSTOMER','MANAGER'],[],'record');box(290,505,250,116,'OrderStatus',['UNPAID','PAID'],[],'record');box(558,505,250,116,'PaymentStatus',['PENDING','SUCCESS','FAILED'],[],'record');box(826,505,272,150,'Sort',['PRICE_ASC; PRICE_DESC','NEWEST; MOST_POPULAR','HIGHEST_RATED'],[],'record');
 // Enumerations are not Java records; replace the stereotype in these four boxes.
 a=a.map((v,i)=>v.includes('&lt;&lt;record&gt;&gt;')&&/ y="520"/.test(v)?v.replace('&lt;&lt;record&gt;&gt;','&lt;&lt;enumeration&gt;&gt;'):v);
 txt(22,685,'Nested records belong to the enclosing service shown in their qualified name. PublicComment is the public review projection.',12);
 txt(22,704,'Value-type invariants: nonnegative Money, positive Quantity, RatingValue from 1 to 5. Reset is private; cart snapshots are immutable.',12);save('class-support');
 start('Object diagram | One paid purchase and its review',1120,685);
 line([[260,100],[385,100]],'assoc','customerId = U1',322,90);line([[625,100],[795,100]],'assoc','orderId = O1',708,90);line([[505,155],[505,220]],'assoc','items[0]',557,190);line([[385,130],[310,130],[310,270],[260,270]],'assoc','shippingAddress',305,208);line([[625,270],[795,270]],'assoc','productId = P1',706,260);line([[915,320],[915,365],[480,365],[480,400]],'assoc');line([[915,320],[915,400]],'assoc');line([[1020,320],[1065,320],[1065,585],[915,585]],'assoc');
 box(22,55,238,100,'buyer : User',['id = U1; role = CUSTOMER','cart = {}'],[],'object');box(385,55,240,100,'order : Order',['id = O1; status = PAID','customerId = U1; total = 40'],[],'object');box(795,55,300,100,'payment : Payment',['orderId = O1; amount = 40','status = SUCCESS; reference = SIM-*'],[],'object');
 box(22,220,238,100,'home : Address',['id = A1; city = Tehran','defaultAddress = true'],[],'object');box(385,220,240,100,'item : OrderItem',['productId = P1; name = Book','unitPrice = 20; quantity = 2'],[],'object');box(795,220,300,100,'book : Product',['id = P1; stock = 3; active = true','name = Book; price = 20'],[],'object');
 box(22,400,238,100,'ledger : InventoryLedger',['entries = [opening, purchase]','entries[0].stockAfter = 5'],[],'object');box(385,400,240,100,'rating : Rating',['userId = U1; productId = P1','value = 4'],[],'object');box(795,400,300,100,'comment : Comment',['userId = U1; productId = P1','text = "Good book"'],[],'object');box(385,545,530,92,'purchase : InventoryChange',['actorId = U1; productId = P1; delta = -2; stockAfter = 3','reason = Paid order O1'],[],'object');line([[140,500],[140,585],[385,585]],'assoc','entries[1]',260,576);
 txt(22,654,'Illustrative reachable snapshot; U1, O1, P1 and A1 are UUID aliases. SIM-* abbreviates the simulated reference.',12);txt(22,672,'Prices in TOMAN; public comments expose only text and time. ProductId, userId and actorId denote UUID links.',12);save('object');
 start('Component diagram | Logical components within one application',1120,660);
 line([[210,125],[340,125]],'dep','calls',275,114);line([[570,125],[760,125]],'dep','domain types',666,114);line([[455,200],[455,270]],'dep','shared state',518,235);line([[570,155],[690,155],[690,310],[760,310]],'dep','payment contract',685,248);line([[455,400],[455,460]],'dep','inventory',500,430);line([[760,340],[700,340],[700,520],[760,520]],'dep');line([[570,520],[760,520]],'dep');
 box(22,70,188,130,'Presentation',['shop.Main','shop.cli.ShopCli','stdin / stdout'],[],'component');box(340,70,230,130,'Application services',['UserService, ProductService','OrderService, PaymentService','ProductReviewService'],[],'component');box(760,70,330,130,'Domain model',['User, Product, Category, Address','Order, OrderItem, Payment','Comment, Rating, value types'],[],'component');
 box(340,270,230,130,'In-memory state',['Shop','maps / lists, current user','shared payment attempts'],[],'component');box(760,270,330,130,'Payment adapter',['OrderService.PaymentGateway','OrderService.SimulatedGateway','Receipt; local simulated charge'],[],'component',green);
 box(340,460,230,125,'Inventory auditing',['InventoryLedger','InventoryChange history'],[],'component');box(760,460,330,125,'Password hashing',['PasswordHasher','Pbkdf2PasswordHasher','JDK crypto provider'],[],'component',green);
 // Password dependency from UserService, separate from payment adapter.
 a=a.filter(v=>!v.includes('760,340 700,340 700,520 760,520')&&!v.includes('570,520 760,520'));line([[570,175],[630,175],[630,495],[760,495]],'dep','hash / matches',688,482);
 txt(22,620,'Dashed arrows indicate use dependencies. Components are logical modules, not independently deployed services.',13);txt(22,638,'All data and adapters remain in one JVM; no database, network payment provider or external mail/SMS service.',13);save('component');
 start('Deployment diagram | Local Java 17+ runtime',1120,600);
 rect(25,60,1070,495,white,edge);txt(45,90,'<<device>> Developer / user workstation',18,'start',true);rect(55,112,1010,407,'#f8fafc',edge);txt(75,143,'<<executionEnvironment>> Operating system (Windows or Linux)',17,'start',true);rect(85,170,950,320,white,edge);txt(105,201,'<<executionEnvironment>> JVM 17+ - single Java process',17,'start',true);
 box(110,235,395,137,'Compiled application',['out/ (run.sh or run.bat)','OR target/online-shop-1.0.0.jar','entry point: shop.Main'],[],'artifact');box(635,235,375,137,'Runtime heap',['Shop maps and lists, cart / session','InventoryLedger, payment attempts','simulated gateway and password hasher'],[],'class');line([[505,300],[635,300]],'dep','allocates',570,290);txt(110,418,'Terminal: local stdin / stdout. No persistent database or remote service.',15);txt(110,443,'JDK 17 required to compile; data is lost on JVM exit.',15);txt(25,580,'The JAR and compiled classes are alternative packaging routes, not separate nodes.',13);save('deployment');
 start('Sequence diagram | Payment orchestration (bonus)',1120,820);
 const xs=[88,265,448,635,825,1030];
 const names=['cli : ShopCli','orders : OrderService','pay : PaymentService','shop : Shop','gateway : PaymentGateway','ledger : InventoryLedger'];
 for(let i=0;i<xs.length;i++){let W=i===4?184:i===5?165:160;let X=xs[i]-W/2;rect(X,48,W,40,blue);txt(X+W/2,72,names[i],i===4||i===5?12:13,'middle',true);line([[xs[i],88],[xs[i],785]],'return')}
 // Lifelines should be dashed without arrowheads.
 a=a.map(v=>v.includes('marker-end="url(#arrow)"')&&v.includes(',88 ')&&v.includes(',785"')?v.replace(' marker-end="url(#arrow)"',''):v);
 function msg(i,j,y,t,kind='call'){line([[xs[i],y],[xs[j],y]],kind,t,(xs[i]+xs[j])/2,y-6)}
 function self(i,y,t){line([[xs[i],y],[xs[i]+110,y],[xs[i]+110,y+16],[xs[i],y+16]],'call');txt(xs[i]+4,y-5,t,12)}
 msg(0,1,118,'pay(orderId, mode)');msg(1,2,148,'pay(orderId, mode)');msg(2,3,179,'findOwnedOrder.apply(id)');msg(3,2,205,'owned Order','return');
 self(2,237,'requirePayable(order)');txt(22,271,'[Initial validation fails: exception propagates, no attempt created]',12);self(2,298,'create PENDING; attempts.add');msg(2,4,345,'charge(paymentId, amount, mode)');msg(4,2,377,'Receipt / RuntimeException','return');
 rect(12,398,1096,384,'none',edge);rect(12,398,120,23,blue);txt(21,414,'alt',12,'start',true);txt(147,414,'[gateway exception or receipt rejected]',13,'start',true);self(2,449,'finish(false, ref or empty)');msg(2,1,479,'FAILED Payment','return');msg(1,0,500,'return Payment','return');
 line([[12,512],[1108,512]],'assoc');txt(22,530,'[receipt accepted but order / stock recheck fails]',13,'start',true);self(2,554,'requirePayable; finish(false, ref)');msg(2,1,585,'IllegalArgumentException','return');msg(1,0,607,'propagate error','return');
 line([[12,618],[1108,618]],'assoc');txt(22,636,'[receipt accepted and recheck passes]',13,'start',true);self(2,654,'requirePayable(order)');msg(2,5,691,'adjustStock(product, customerId, -quantity, reason) [each item]');self(2,714,'finish(true, ref); order.markPaid()');msg(2,1,750,'SUCCESS Payment','return');msg(1,0,770,'return Payment','return');
 txt(22,802,'Both requirePayable calls check UNPAID status and every item using Shop.product and InventoryLedger.requireAvailable.',12);save('payment-sequence');
 return results;
}
for(const [name,svg] of Object.entries(diagrams()))writeFileSync(new URL(name+'.svg',import.meta.url),svg);
