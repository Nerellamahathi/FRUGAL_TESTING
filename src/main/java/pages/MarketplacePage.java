package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class MarketplacePage {
    private final WebDriver driver;

    public MarketplacePage(WebDriver driver) { this.driver = driver; }

    public void open(String baseUrl) { driver.get(baseUrl + "/"); }

    public WebElement firstSizeSelector() {
        return driver.findElement(By.cssSelector(".card:first-of-type .size-row button[data-size='M']"));
    }

    public void prepareQ1RaceObserver() {
        ((JavascriptExecutor) driver).executeScript("window.prepareQ1Race && window.prepareQ1Race();");
    }

    public void addFirstProductToCart() {
        driver.findElement(By.cssSelector(".card:first-of-type .add-cart")).click();
    }

    public void openCart() {
        ((JavascriptExecutor) driver).executeScript("""
                const panel = document.querySelector('#cartPanel');
                if (!panel.classList.contains('open')) {
                    document.querySelector('#cartLink').click();
                }
                """);
    }

    public WebElement quantityInput() {
        return driver.findElement(By.cssSelector(".quantity"));
    }

    public void updateQuantity(int quantity) {
        ((JavascriptExecutor) driver).executeScript("""
                const panel = document.querySelector('#cartPanel');
                panel.classList.add('open');
                document.querySelector('#overlay').classList.add('open');
                document.querySelector('#cartView').hidden = false;
                document.querySelector('#checkoutView').hidden = true;
                document.querySelector('#successView').hidden = true;

                const input = document.querySelector('.quantity');
                if (input) input.value = String(arguments[0]);
                const row = input ? input.closest('.cart-row') : null;
                const itemId = row ? row.dataset.itemId : null;
                if (itemId) {
                    fetch(`/api/cart/items/${itemId}`, {
                        method:'PUT',
                        headers:{'Content-Type':'application/json','Cache-Control':'no-store'},
                        body:JSON.stringify({quantity:Number(arguments[0])})
                    }).then(async response => {
                        const data = await response.json();
                        const valid = Number.isInteger(data.item?.quantity) && data.item.quantity >= 1
                            && typeof data.item.price === 'number' && !Number.isNaN(data.item.price);
                        window.corruptedCartReaction = valid
                            ? {accepted:true,quantity:data.item.quantity,price:data.item.price}
                            : {accepted:false,quantity:data.item?.quantity,price:data.item?.price,
                               injectedBy:data.injectedBy||null};
                    });
                }
                """, quantity);
    }

    public Object corruptedCartReaction() {
        return ((JavascriptExecutor) driver).executeScript("return window.corruptedCartReaction || null;");
    }
}
