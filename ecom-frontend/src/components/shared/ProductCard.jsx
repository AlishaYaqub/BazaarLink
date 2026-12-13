import { FaMapMarkerAlt, FaShoppingCart, FaStore } from "react-icons/fa";
import truncateText from "../../utils/truncateText";
import { useDispatch, useSelector } from "react-redux";
import { addToCart } from "../../store/actions";
import toast from "react-hot-toast";
import { getEffectiveRole } from "../../utils/role";
import { formatPrice } from "../../utils/formatPrice";
import { resolveImageUrl } from "../../api/api";
import { Link } from "react-router-dom";

const conditionLabel = {
  NEW: "New",
  LIKE_NEW: "Like New",
  USED: "Used",
  REFURBISHED: "Refurbished",
};

const ProductCard = ({
  productId,
  publicId,
  productName,
  image,
  description,
  quantity,
  price,
  discount,
  specialPrice,
  condition,
  storeName,
  storeCity,
  categoryName,
  about = false,
}) => {
  const isAvailable = Number(quantity) > 0;
  const dispatch = useDispatch();
  const { user } = useSelector((state) => state.auth);
  const effectiveRole = getEffectiveRole(user);
  const canShop = !effectiveRole || effectiveRole === "USER";
  const hasDiscount = Number(discount) > 0 && Number(specialPrice) < Number(price);
  const detailPath = `/products/${publicId || productId}`;

  const addToCartHandler = () => {
    if (!canShop) {
      toast.error("Seller and Admin accounts cannot buy products.");
      return;
    }
    dispatch(
      addToCart(
        {
          productId,
          publicId,
          productName,
          image,
          description,
          specialPrice: specialPrice ?? price,
          price,
          discount,
          availableStock: quantity,
          storeName,
        },
        1,
        toast
      )
    );
  };

  return (
    <div className="bg-white border border-slate-200 rounded-xl shadow-xs hover:shadow-md overflow-hidden transition-shadow duration-200 flex flex-col justify-between">
      <div>
        <Link to={about ? "/products" : detailPath} className="block relative w-full overflow-hidden aspect-[4/3] bg-slate-100">
          <img
            className="w-full h-full object-cover transition-transform duration-300 hover:scale-105"
            src={resolveImageUrl(image)}
            alt={productName}
          />
          {hasDiscount && (
            <span className="absolute top-3 left-3 bg-[#B45309] text-white text-xs font-bold px-2.5 py-1 rounded-md shadow-xs">
              -{Number(discount).toFixed(0)}%
            </span>
          )}
          {condition && (
            <span className="absolute top-3 right-3 bg-[#0F2942]/90 text-white text-[11px] font-semibold px-2.5 py-1 rounded-md">
              {conditionLabel[condition] || condition}
            </span>
          )}
        </Link>

        <div className="p-4">
          {categoryName && (
            <div className="text-[11px] font-semibold uppercase tracking-wider text-[#0F766E] mb-1">
              {categoryName}
            </div>
          )}

          <Link to={about ? "/products" : detailPath}>
            <h3 className="text-base font-bold text-slate-900 hover:text-[#0F766E] transition line-clamp-2 min-h-[2.75rem]">
              {truncateText(productName, 56)}
            </h3>
          </Link>

          <p className="text-slate-600 text-xs mt-1.5 line-clamp-2 min-h-[2.25rem]">
            {truncateText(description, 90)}
          </p>

          {(storeName || storeCity) && (
            <div className="mt-3 pt-2.5 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
              <span className="flex items-center gap-1 truncate">
                <FaStore className="text-slate-400 shrink-0" />
                <span className="truncate">{storeName}</span>
              </span>
              {storeCity && (
                <span className="flex items-center gap-1 shrink-0 ml-2">
                  <FaMapMarkerAlt className="text-slate-400" />
                  {storeCity}
                </span>
              )}
            </div>
          )}
        </div>
      </div>

      {!about && (
        <div className="px-4 pb-4 pt-1 flex items-end justify-between gap-2">
          <div>
            {hasDiscount && (
              <div className="text-xs text-slate-400 line-through">
                {formatPrice(price)}
              </div>
            )}
            <div className="text-lg font-extrabold text-slate-900">
              {formatPrice(specialPrice ?? price)}
            </div>
            <div className={`text-[11px] font-medium ${isAvailable ? "text-emerald-700" : "text-rose-600"}`}>
              {isAvailable ? `${quantity} in stock` : "Out of stock"}
            </div>
          </div>

          <button
            type="button"
            disabled={!isAvailable || !canShop}
            onClick={addToCartHandler}
            className={`inline-flex items-center justify-center gap-1.5 py-2 px-3.5 rounded-lg text-xs font-semibold text-white transition ${
              !canShop || !isAvailable
                ? "bg-slate-300 text-slate-600 cursor-not-allowed"
                : "bg-[#0F766E] hover:bg-[#0D9488] cursor-pointer"
            }`}
          >
            <FaShoppingCart />
            {!canShop ? "Buyer Only" : isAvailable ? "Add to Cart" : "Sold Out"}
          </button>
        </div>
      )}
    </div>
  );
};

export default ProductCard;
