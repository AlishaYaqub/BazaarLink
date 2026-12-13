import { useEffect, useState } from "react";
import { HiOutlineTrash } from "react-icons/hi";
import SetQuantity from "./SetQuantity";
import { useDispatch } from "react-redux";
import { decreaseCartQuantity, increaseCartQuantity, removeFromCart } from "../../store/actions";
import toast from "react-hot-toast";
import { formatPrice } from "../../utils/formatPrice";
import { resolveImageUrl } from "../../api/api";
import { Link } from "react-router-dom";

const ItemContent = (item) => {
  const {
    productId,
    publicId,
    productName,
    image,
    quantity,
    specialPrice,
    price,
    storeName,
    acceptedOfferId,
  } = item;

  const [currentQuantity, setCurrentQuantity] = useState(quantity);
  const dispatch = useDispatch();

  useEffect(() => {
    setCurrentQuantity(quantity);
  }, [quantity]);

  const unit = Number(specialPrice ?? price ?? 0);

  const handleQtyIncrease = () => {
    dispatch(increaseCartQuantity(item, toast, currentQuantity, setCurrentQuantity));
  };

  const handleQtyDecrease = () => {
    if (currentQuantity > 1) {
      const next = currentQuantity - 1;
      setCurrentQuantity(next);
      dispatch(decreaseCartQuantity(item, next, toast));
    }
  };

  const removeItemFromCart = () => {
    dispatch(removeFromCart(item, toast));
  };

  return (
    <div className="grid md:grid-cols-5 grid-cols-1 gap-4 items-center px-6 py-4">
      <div className="md:col-span-2 flex items-center gap-4">
        <img
          src={resolveImageUrl(image)}
          alt={productName}
          className="h-20 w-24 object-cover rounded-lg border border-slate-200 bg-slate-100 shrink-0"
        />
        <div className="min-w-0">
          <Link
            to={`/products/${publicId || productId}`}
            className="text-sm font-bold text-slate-900 hover:text-[#0F766E] line-clamp-2"
          >
            {productName}
          </Link>
          {storeName && (
            <div className="text-xs text-slate-500 mt-0.5">Seller: {storeName}</div>
          )}
          {acceptedOfferId && (
            <span className="inline-block mt-1 px-2 py-0.5 rounded bg-emerald-50 text-emerald-700 text-[10px] font-semibold">
              Accepted C2C Offer Price
            </span>
          )}
          <div className="mt-2">
            <button
              type="button"
              onClick={removeItemFromCart}
              className="inline-flex items-center gap-1 text-xs font-semibold text-rose-600 hover:text-rose-800 cursor-pointer"
            >
              <HiOutlineTrash size={14} />
              Remove
            </button>
          </div>
        </div>
      </div>

      <div className="md:text-center text-sm font-semibold text-slate-700">
        <span className="md:hidden text-xs text-slate-500 mr-2">Price:</span>
        {formatPrice(unit)}
      </div>

      <div className="md:justify-self-center">
        <SetQuantity
          quantity={currentQuantity}
          cardCounter={true}
          handeQtyIncrease={handleQtyIncrease}
          handleQtyDecrease={handleQtyDecrease}
        />
      </div>

      <div className="md:text-right text-sm font-bold text-slate-900">
        <span className="md:hidden text-xs text-slate-500 mr-2">Line Total:</span>
        {formatPrice(unit * Number(currentQuantity))}
      </div>
    </div>
  );
};

export default ItemContent;
