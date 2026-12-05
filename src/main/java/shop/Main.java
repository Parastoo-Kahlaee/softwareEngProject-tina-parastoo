package shop;

import shop.cli.ShopCli;
import shop.service.Shop;

public final class Main {
    private Main(){ }
    public static void main(String[] args){new ShopCli(new Shop(),System.in,System.out).run();}
}
