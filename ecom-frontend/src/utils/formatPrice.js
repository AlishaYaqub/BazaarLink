export const formatPrice = (amount) => {
  const num = Number(amount || 0);
  return `PKR ${num.toLocaleString("en-PK", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
};

export const formatPriceCalculation = (quantity, price) => {
  return (Number(quantity || 0) * Number(price || 0)).toFixed(2);
};

export const formatRevenue = (value) => {
  const num = Number(value || 0);
  if (num >= 1e9) return `PKR ${(num / 1e9).toFixed(2)}B`;
  if (num >= 1e6) return `PKR ${(num / 1e6).toFixed(2)}M`;
  if (num >= 1e3) return `PKR ${(num / 1e3).toFixed(1)}K`;
  return formatPrice(num);
};

export const formatDateTime = (isoString) => {
  if (!isoString) return "-";
  try {
    return new Date(isoString).toLocaleString("en-PK", {
      year: "numeric",
      month: "short",
      day: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    });
  } catch {
    return isoString;
  }
};
