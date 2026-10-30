import { describe, it, expect } from 'vitest';
import { generateCode128Barcode } from './barcode';

describe('generateCode128Barcode', () => {
  it('generates barcode with default fallback when empty or null', () => {
    const result = generateCode128Barcode(null);
    expect(result.code).toBe('890123456001');
    expect(result.bars.length).toBeGreaterThan(0);
    expect(result.totalWidth).toBeGreaterThan(0);
  });

  it('correctly encodes demo product barcode 890123456001', () => {
    const result = generateCode128Barcode('890123456001');
    expect(result.code).toBe('890123456001');
    expect(result.bars.length).toBe(46); // 15 symbols (start + 12 chars + checksum + stop): 14*3 + 4 = 46 bars
    expect(result.height).toBe(64);
    // All bars should have positive width and x coordinates
    for (const bar of result.bars) {
      expect(bar.width).toBeGreaterThanOrEqual(2);
      expect(bar.x).toBeGreaterThanOrEqual(20); // 10 quiet modules * 2
      expect(bar.height).toBe(64);
    }
  });

  it('correctly encodes alphanumeric SKU codes like DEMO-SKU-001', () => {
    const result = generateCode128Barcode('DEMO-SKU-001');
    expect(result.code).toBe('DEMO-SKU-001');
    expect(result.bars.length).toBe(46);
    expect(result.totalWidth).toBeGreaterThan(0);
  });

  it('dynamically changes pattern when product code changes', () => {
    const codeA = generateCode128Barcode('890123456001');
    const codeB = generateCode128Barcode('8901234500012');
    expect(codeA.code).not.toBe(codeB.code);
    expect(codeA.totalWidth).not.toBe(codeB.totalWidth);
  });
});

