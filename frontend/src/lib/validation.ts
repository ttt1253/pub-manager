const YEAR_MONTH_PATTERN = /^\d{4}-(0[1-9]|1[0-2])$/;
const POSITIVE_NUMBER_PATTERN = /^(?:0|[1-9]\d*)(?:\.\d+)?$/;
const INTEGER_PATTERN = /^\d+$/;

export function isValidYearMonth(value: string): boolean {
  return YEAR_MONTH_PATTERN.test(value.trim());
}

export function isPositiveNumber(value: string): boolean {
  if (!POSITIVE_NUMBER_PATTERN.test(value.trim())) {
    return false;
  }

  return Number(value) > 0;
}

export function isNonNegativeNumber(value: string): boolean {
  if (!POSITIVE_NUMBER_PATTERN.test(value.trim())) {
    return false;
  }

  return Number(value) >= 0;
}

export function isPositiveInteger(value: string): boolean {
  if (!INTEGER_PATTERN.test(value.trim())) {
    return false;
  }

  return Number(value) > 0;
}

export function hasDateValue(value: string): boolean {
  return value.trim().length > 0;
}
