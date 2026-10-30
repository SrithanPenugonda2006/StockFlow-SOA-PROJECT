import React from "react";
import { render, screen, fireEvent } from "@testing-library/react";
import { describe, it, expect, beforeEach } from "vitest";
import { CartProvider, useCart } from "./CartContext";

const TestCartComponent = () => {
  const {
    cart,
    addToCart,
    removeFromCart,
    updateQuantity,
    clearCart,
    totalItems,
    totalAmount,
  } = useCart();

  return (
    <div>
      <div data-testid="total-items">{totalItems}</div>
      <div data-testid="total-amount">{totalAmount}</div>
      <button
        data-testid="add-item-1"
        onClick={() =>
          addToCart({
            productId: 1,
            name: "Mechanical Keyboard",
            sku: "TECH-KB-001",
            price: 1499,
          })
        }
      >
        Add Item 1
      </button>
      <button
        data-testid="add-item-2"
        onClick={() =>
          addToCart({
            productId: 2,
            name: "Gaming Mouse",
            sku: "TECH-MS-002",
            price: 4999,
          }, 2)
        }
      >
        Add Item 2 (qty 2)
      </button>
      <button
        data-testid="update-qty-1"
        onClick={() => updateQuantity(1, 3)}
      >
        Update Qty Item 1 to 3
      </button>
      <button
        data-testid="remove-item-2"
        onClick={() => removeFromCart(2)}
      >
        Remove Item 2
      </button>
      <button data-testid="clear-cart" onClick={clearCart}>
        Clear Cart
      </button>
      <div data-testid="cart-count">{cart.length}</div>
    </div>
  );
};

describe("CartContext Functionality (Phase 18)", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it("handles adding items, updating quantities, totals, removing items, and clearing", () => {
    render(
      <CartProvider>
        <TestCartComponent />
      </CartProvider>
    );

    // Initial empty state
    expect(screen.getByTestId("total-items").textContent).toBe("0");
    expect(screen.getByTestId("total-amount").textContent).toBe("0");
    expect(screen.getByTestId("cart-count").textContent).toBe("0");

    // Add Item 1 (qty 1, price 1499)
    fireEvent.click(screen.getByTestId("add-item-1"));
    expect(screen.getByTestId("cart-count").textContent).toBe("1");
    expect(screen.getByTestId("total-items").textContent).toBe("1");
    expect(screen.getByTestId("total-amount").textContent).toBe("1499");

    // Add Item 2 (qty 2, price 4999 each = 9998)
    fireEvent.click(screen.getByTestId("add-item-2"));
    expect(screen.getByTestId("cart-count").textContent).toBe("2");
    expect(screen.getByTestId("total-items").textContent).toBe("3");
    expect(screen.getByTestId("total-amount").textContent).toBe("11497"); // 1499 + 9998

    // Update quantity of Item 1 to 3 (3 * 1499 = 4497 + 9998 = 14495)
    fireEvent.click(screen.getByTestId("update-qty-1"));
    expect(screen.getByTestId("total-items").textContent).toBe("5"); // 3 + 2
    expect(screen.getByTestId("total-amount").textContent).toBe("14495");

    // Remove Item 2
    fireEvent.click(screen.getByTestId("remove-item-2"));
    expect(screen.getByTestId("cart-count").textContent).toBe("1");
    expect(screen.getByTestId("total-items").textContent).toBe("3");
    expect(screen.getByTestId("total-amount").textContent).toBe("4497");

    // Clear Cart
    fireEvent.click(screen.getByTestId("clear-cart"));
    expect(screen.getByTestId("cart-count").textContent).toBe("0");
    expect(screen.getByTestId("total-items").textContent).toBe("0");
    expect(screen.getByTestId("total-amount").textContent).toBe("0");
  });
});
