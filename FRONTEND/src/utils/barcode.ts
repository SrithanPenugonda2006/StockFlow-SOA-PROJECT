/**
 * Standard Code 128 (Subset B) Barcode Generator
 * Generates exact vector bar geometry for high-contrast SVG rendering.
 * Supports alphanumeric SKU codes and numeric barcodes (EAN/UPC/Code 128).
 */

export interface BarcodeRect {
  x: number;
  width: number;
  height: number;
}

export interface BarcodeData {
  code: string;
  totalWidth: number;
  height: number;
  bars: BarcodeRect[];
}

// Code 128 pattern table for symbols 0 to 106 (ISO/IEC 15417)
// Each 6-character string represents the widths of alternating bars and spaces summing to 11 modules.
// Symbol 106 (Stop) has 7 characters summing to 13 modules.
const CODE128_PATTERNS: string[] = [
  '212222', '222122', '222221', '121223', '121322', '131222', '122213', '122312', '132212', '221213', // 0-9
  '221312', '231212', '112232', '122132', '122231', '113222', '123122', '123221', '223211', '221132', // 10-19
  '221231', '213212', '223112', '312131', '311222', '321122', '321221', '312212', '322112', '322211', // 20-29
  '212123', '212321', '232121', '111323', '131123', '131321', '112313', '132113', '132311', '211313', // 30-39
  '231113', '231311', '112133', '112331', '132131', '113123', '113321', '133121', '313121', '211331', // 40-49
  '231131', '213113', '213311', '213131', '311123', '311321', '331121', '312113', '312311', '332111', // 50-59
  '314111', '221411', '431111', '111224', '111422', '121124', '121421', '141122', '141221', '112214', // 60-69
  '112412', '122114', '122411', '142112', '142211', '241211', '221114', '413111', '241112', '134111', // 70-79
  '111242', '121142', '121241', '114212', '124112', '124211', '411212', '421112', '421211', '212141', // 80-89
  '214121', '412121', '111143', '111341', '131141', '114113', '114311', '411113', '411311', '113141', // 90-99
  '114131', '311141', '411131', '211412', '211214', '211232', '2331112'                               // 100-106
];

const START_CODE_B = 104;
const STOP_CODE = 106;

export interface BarcodeOptions {
  height?: number;
  moduleWidth?: number;
  quietZoneModules?: number;
}

/**
 * Encodes an input string into Code 128B bar widths and calculates vector positions.
 */
export function generateCode128Barcode(
  codeStr: string | undefined | null,
  options?: BarcodeOptions
): BarcodeData {
  const code = (codeStr && codeStr.trim().length > 0) ? codeStr.trim() : '890123456001';
  const height = options?.height ?? 64;
  const moduleWidth = options?.moduleWidth ?? 2;
  const quietZoneModules = options?.quietZoneModules ?? 10;

  // Code 128B start symbol and character values
  const symbolIndices: number[] = [START_CODE_B];
  let checksum = START_CODE_B;

  for (let i = 0; i < code.length; i++) {
    const charCode = code.charCodeAt(i);
    // Standard ASCII 32-126
    const val = (charCode >= 32 && charCode <= 126) ? (charCode - 32) : 0;
    symbolIndices.push(val);
    checksum += (i + 1) * val;
  }

  // Append checksum modulo 103 and stop code
  symbolIndices.push(checksum % 103);
  symbolIndices.push(STOP_CODE);

  // Generate alternating bar and space widths
  let currentX = quietZoneModules * moduleWidth;
  const bars: BarcodeRect[] = [];

  for (const sym of symbolIndices) {
    const pattern = CODE128_PATTERNS[sym] || CODE128_PATTERNS[0];
    for (let pIdx = 0; pIdx < pattern.length; pIdx++) {
      const width = parseInt(pattern[pIdx], 10) * moduleWidth;
      // Even index is a solid black bar; odd index is a space
      if (pIdx % 2 === 0) {
        bars.push({
          x: currentX,
          width,
          height,
        });
      }
      currentX += width;
    }
  }

  const totalWidth = currentX + quietZoneModules * moduleWidth;

  return {
    code,
    totalWidth,
    height,
    bars,
  };
}

