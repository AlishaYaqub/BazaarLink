import { FormControl, InputLabel, MenuItem, Select } from "@mui/material";
import { useEffect, useState } from "react";
import { FiRefreshCw, FiSearch } from "react-icons/fi";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";

const Filter = ({ categories }) => {
  const [searchParams] = useSearchParams();
  const pathname = useLocation().pathname;
  const navigate = useNavigate();

  const [category, setCategory] = useState(searchParams.get("category") || "all");
  const [condition, setCondition] = useState(searchParams.get("condition") || "all");
  const [sortSelection, setSortSelection] = useState(
    `${searchParams.get("sortBy") || "createdAt"}:${searchParams.get("sortby") || "desc"}`
  );
  const [searchTerm, setSearchTerm] = useState(searchParams.get("keyword") || "");
  const [minPrice, setMinPrice] = useState(searchParams.get("minPrice") || "");
  const [maxPrice, setMaxPrice] = useState(searchParams.get("maxPrice") || "");

  useEffect(() => {
    setCategory(searchParams.get("category") || "all");
    setCondition(searchParams.get("condition") || "all");
    setSortSelection(`${searchParams.get("sortBy") || "createdAt"}:${searchParams.get("sortby") || "desc"}`);
    setSearchTerm(searchParams.get("keyword") || "");
    setMinPrice(searchParams.get("minPrice") || "");
    setMaxPrice(searchParams.get("maxPrice") || "");
  }, [searchParams]);

  useEffect(() => {
    const handler = setTimeout(() => {
      const next = new URLSearchParams(searchParams);
      if (searchTerm.trim()) {
        next.set("keyword", searchTerm.trim());
      } else {
        next.delete("keyword");
      }
      if (next.toString() !== searchParams.toString()) {
        next.set("page", "1");
        navigate(`${pathname}?${next.toString()}`);
      }
    }, 500);
    return () => clearTimeout(handler);
  }, [searchTerm]);

  const updateParam = (key, value) => {
    const next = new URLSearchParams(searchParams);
    if (!value || value === "all") {
      next.delete(key);
    } else {
      next.set(key, value);
    }
    next.set("page", "1");
    navigate(`${pathname}?${next.toString()}`);
  };

  const handleSortChange = (e) => {
    const val = e.target.value;
    setSortSelection(val);
    const [sb, so] = val.split(":");
    const next = new URLSearchParams(searchParams);
    next.set("sortBy", sb);
    next.set("sortby", so);
    next.set("page", "1");
    navigate(`${pathname}?${next.toString()}`);
  };

  const applyPriceFilter = () => {
    const next = new URLSearchParams(searchParams);
    if (minPrice) next.set("minPrice", minPrice);
    else next.delete("minPrice");
    if (maxPrice) next.set("maxPrice", maxPrice);
    else next.delete("maxPrice");
    next.set("page", "1");
    navigate(`${pathname}?${next.toString()}`);
  };

  const handleClearFilters = () => {
    setSearchTerm("");
    setMinPrice("");
    setMaxPrice("");
    navigate(pathname);
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-4 shadow-xs space-y-4">
      <div className="flex lg:flex-row flex-col gap-3 items-stretch lg:items-center justify-between">
        {/* Search */}
        <div className="relative flex items-center lg:w-[340px] w-full">
          <input
            type="text"
            placeholder="Search listings (e.g., iPhone, ThinkPad, Pottery)..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="border border-slate-300 text-slate-800 rounded-lg py-2 pl-9 pr-3 w-full text-sm focus:outline-hidden focus:ring-2 focus:ring-[#0F766E]"
          />
          <FiSearch className="absolute left-3 text-slate-500" size={16} />
        </div>

        <div className="flex flex-wrap gap-3 items-center">
          <FormControl size="small" sx={{ minWidth: 160 }}>
            <InputLabel id="cat-filter-label">Category</InputLabel>
            <Select
              labelId="cat-filter-label"
              value={category}
              label="Category"
              onChange={(e) => updateParam("category", e.target.value)}
            >
              <MenuItem value="all">All Categories</MenuItem>
              {(categories || []).map((item) => (
                <MenuItem key={item.categoryId} value={item.categoryName}>
                  {item.categoryName}
                </MenuItem>
              ))}
            </Select>
          </FormControl>

          <FormControl size="small" sx={{ minWidth: 140 }}>
            <InputLabel id="cond-filter-label">Condition</InputLabel>
            <Select
              labelId="cond-filter-label"
              value={condition}
              label="Condition"
              onChange={(e) => updateParam("condition", e.target.value)}
            >
              <MenuItem value="all">Any Condition</MenuItem>
              <MenuItem value="NEW">New</MenuItem>
              <MenuItem value="LIKE_NEW">Like New</MenuItem>
              <MenuItem value="USED">Used</MenuItem>
              <MenuItem value="REFURBISHED">Refurbished</MenuItem>
            </Select>
          </FormControl>

          <FormControl size="small" sx={{ minWidth: 170 }}>
            <InputLabel id="sort-filter-label">Sort By</InputLabel>
            <Select
              labelId="sort-filter-label"
              value={sortSelection}
              label="Sort By"
              onChange={handleSortChange}
            >
              <MenuItem value="createdAt:desc">Newest / Relevance</MenuItem>
              <MenuItem value="price:asc">Price: Low to High</MenuItem>
              <MenuItem value="price:desc">Price: High to Low</MenuItem>
            </Select>
          </FormControl>
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-slate-100">
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <span className="text-slate-600 font-medium">Price (PKR):</span>
          <input
            type="number"
            min="0"
            placeholder="Min PKR"
            value={minPrice}
            onChange={(e) => setMinPrice(e.target.value)}
            className="w-28 border border-slate-300 rounded-md px-2.5 py-1.5 text-sm"
          />
          <span className="text-slate-400">to</span>
          <input
            type="number"
            min="0"
            placeholder="Max PKR"
            value={maxPrice}
            onChange={(e) => setMaxPrice(e.target.value)}
            className="w-28 border border-slate-300 rounded-md px-2.5 py-1.5 text-sm"
          />
          <button
            type="button"
            onClick={applyPriceFilter}
            className="bg-[#0F2942] hover:bg-[#1E3A5F] text-white text-xs font-semibold px-3 py-2 rounded-md transition"
          >
            Apply Price
          </button>
        </div>

        <button
          type="button"
          onClick={handleClearFilters}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-700 border border-slate-300 hover:bg-slate-100 px-3 py-2 rounded-md transition"
        >
          <FiRefreshCw size={14} />
          Clear Filters
        </button>
      </div>
    </div>
  );
};

export default Filter;
