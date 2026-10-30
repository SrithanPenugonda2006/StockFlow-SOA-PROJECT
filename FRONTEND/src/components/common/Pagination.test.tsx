import React from "react";
import { render, screen, fireEvent } from "@testing-library/react";
import { describe, it, expect, vi } from "vitest";
import { Pagination } from "./Pagination";

describe("Pagination Component (Phase 29)", () => {
  it("renders nothing when total records <= pageSize (6)", () => {
    const { container } = render(
      <Pagination
        currentPage={1}
        totalItems={6}
        pageSize={6}
        onPageChange={vi.fn()}
      />
    );
    expect(container.firstChild).toBeNull();
  });

  it("renders nothing when total items is 0", () => {
    const { container } = render(
      <Pagination
        currentPage={1}
        totalItems={0}
        pageSize={6}
        onPageChange={vi.fn()}
      />
    );
    expect(container.firstChild).toBeNull();
  });

  it("renders pagination controls when total items exceed 6 (e.g., 15 records = 3 pages)", () => {
    const onPageChange = vi.fn();
    render(
      <Pagination
        currentPage={1}
        totalItems={15}
        pageSize={6}
        onPageChange={onPageChange}
      />
    );

    // Showing 1 to 6 of 15 items
    expect(screen.getByText(/Showing/i)).toBeDefined();
    expect(screen.getByText("15")).toBeDefined();

    // Check page buttons
    expect(screen.getByRole("button", { name: "Page 1" })).toBeDefined();
    expect(screen.getByRole("button", { name: "Page 2" })).toBeDefined();
    expect(screen.getByRole("button", { name: "Page 3" })).toBeDefined();

    // Previous should be disabled on first page
    const prevButton = screen.getByRole("button", { name: "Previous page" });
    expect((prevButton as HTMLButtonElement).disabled).toBe(true);

    // Clicking Page 2 triggers onPageChange(2)
    const page2Button = screen.getByRole("button", { name: "Page 2" });
    fireEvent.click(page2Button);
    expect(onPageChange).toHaveBeenCalledWith(2);
  });

  it("supports zero-based pagination for backend API page index", () => {
    const onPageChange = vi.fn();
    render(
      <Pagination
        currentPage={0}
        totalItems={12}
        pageSize={6}
        isZeroBased={true}
        onPageChange={onPageChange}
      />
    );

    // Clicking Next should request page 1 (zero-based for page 2)
    const nextButton = screen.getByRole("button", { name: "Next page" });
    fireEvent.click(nextButton);
    expect(onPageChange).toHaveBeenCalledWith(1);
  });
});
