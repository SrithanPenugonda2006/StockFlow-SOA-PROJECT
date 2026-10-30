import React from 'react';
import { render, screen, waitFor, fireEvent } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { BarcodeScannerPage } from './BarcodeScannerPage';
import { productApi } from '../../api/productApi';
import { inventoryApi } from '../../api/inventoryApi';
import { warehouseApi } from '../../api/warehouseApi';

vi.mock('../../api/productApi', () => ({
  productApi: {
    getProducts: vi.fn(),
  },
}));

vi.mock('../../api/inventoryApi', () => ({
  inventoryApi: {
    getInventoryByProduct: vi.fn(),
  },
}));

vi.mock('../../api/warehouseApi', () => ({
  warehouseApi: {
    getWarehouses: vi.fn(),
  },
}));

const mockProducts = [
  {
    id: 29,
    name: 'Wireless Ergonomic Mouse',
    sku: 'DEMO-SKU-001',
    barcode: '890123456001',
    category: 'Computers & Accessories',
    brand: 'Logitech',
    price: 1499.0,
    unitCost: 850.0,
  },
  {
    id: 30,
    name: 'Mechanical Gaming Keyboard',
    sku: 'KEY-LOG-GM01',
    barcode: '8901234500013',
    category: 'Electronics',
    brand: 'Logitech',
    price: 4999.0,
    unitCost: 3500.0,
  },
];

describe('BarcodeScannerPage Barcode Visibility & Rendering', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    (productApi.getProducts as any).mockResolvedValue({
      content: mockProducts,
      totalElements: 2,
    });
    (warehouseApi.getWarehouses as any).mockResolvedValue([]);
    (inventoryApi.getInventoryByProduct as any).mockResolvedValue([]);
  });

  it('renders official label tag and solid high-contrast SVG barcode for demo product', async () => {
    render(<BarcodeScannerPage />);

    // Check label metadata preserved
    await waitFor(() => {
      expect(screen.getByText(/Official StockFlow Tag/i)).toBeDefined();
      expect(screen.getByText('ID #29')).toBeDefined();
      expect(screen.getByText('Wireless Ergonomic Mouse')).toBeDefined();
      expect(screen.getByText('DEMO-SKU-001')).toBeDefined();
      expect(screen.getByText('Print Standard Label Tag')).toBeDefined();
    });

    // Check human-readable number is rendered in solid black
    const humanNumber = screen.getByText('890123456001');
    expect(humanNumber).toBeDefined();
    expect(humanNumber.className).toContain('text-[#000000]');

    // Check SVG barcode attributes
    const svgElement = screen.getByRole('img', { name: 'Barcode: 890123456001' });
    expect(svgElement).toBeDefined();

    // Verify background rect is white #FFFFFF
    const bgRect = svgElement.querySelector('rect[fill="#FFFFFF"]');
    expect(bgRect).not.toBeNull();
    expect(bgRect?.getAttribute('fill')).toBe('#FFFFFF');

    // Verify barcode bars are solid black #000000
    const blackBars = svgElement.querySelectorAll('rect[fill="#000000"]');
    expect(blackBars.length).toBeGreaterThan(0);
    blackBars.forEach((bar) => {
      expect(bar.getAttribute('fill')).toBe('#000000');
    });
  });

  it('dynamically updates barcode when selecting a different catalog product', async () => {
    render(<BarcodeScannerPage />);

    await waitFor(() => {
      expect(screen.getByText('Wireless Ergonomic Mouse')).toBeDefined();
    });

    // Select second product
    const select = screen.getByRole('combobox');
    fireEvent.change(select, { target: { value: '30' } });

    await waitFor(() => {
      expect(screen.getByText('Mechanical Gaming Keyboard')).toBeDefined();
      expect(screen.getByText('8901234500013')).toBeDefined();
    });

    const newSvg = screen.getByRole('img', { name: 'Barcode: 8901234500013' });
    expect(newSvg).toBeDefined();
  });
});

