import React, { useEffect, useState } from "react";
import { useParams, Link, useNavigate } from "react-router-dom";
import api, { extractErrorMessage, resolveImageUrl } from "../../api/api";
import { formatPrice } from "../../utils/formatPrice";
import Loader from "../shared/Loader";
import ErrorPage from "../shared/ErrorPage";
import { useDispatch, useSelector } from "react-redux";
import { addToCart } from "../../store/actions";
import { getEffectiveRole } from "../../utils/role";
import toast from "react-hot-toast";
import { FaArrowLeft, FaHandshake, FaMapMarkerAlt, FaShoppingCart, FaStore } from "react-icons/fa";

const ProductDetail = () => {
  const { productId } = useParams();
  const navigate = useNavigate();
  const dispatch = useDispatch();
  const { user } = useSelector((state) => state.auth);
  const role = getEffectiveRole(user);
  const isBuyer = !role || role === "USER";

  const [product, setProduct] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [qty, setQty] = useState(1);

  const [offerPrice, setOfferPrice] = useState("");
  const [offerQty, setOfferQty] = useState(1);
  const [offerMessage, setOfferMessage] = useState("");
  const [submittingOffer, setSubmittingOffer] = useState(false);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        setLoading(true);
        const { data } = await api.get(`/public/products/${productId}`);
        if (!active) return;
        setProduct(data);
        setOfferPrice(String(Math.max(1, Math.round(Number(data.specialPrice || data.price) * 0.9))));
        setError(null);
      } catch (e) {
        if (!active) return;
        setError(extractErrorMessage(e, "Product not found"));
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [productId]);

  if (loading) return <Loader />;
  if (error || !product) return <ErrorPage message={error || "Product unavailable"} />;

  const available = Number(product.quantity) > 0;
  const hasDiscount = Number(product.discount) > 0 && Number(product.specialPrice) < Number(product.price);

  const handleAddToCart = () => {
    if (!isBuyer) {
      toast.error("Seller and Admin accounts cannot buy products.");
      return;
    }
    dispatch(
      addToCart(
        {
          ...product,
          availableStock: product.quantity,
        },
        qty,
        toast
      )
    );
  };

  const handleOfferSubmit = async (e) => {
    e.preventDefault();
    if (!user?.id) {
      toast.error("Please log in as a buyer to submit a price offer.");
      navigate("/login");
      return;
    }
    if (role !== "USER") {
      toast.error("Only buyer accounts can submit price offers.");
      return;
    }
    try {
      setSubmittingOffer(true);
      await api.post(`/v1/products/${product.productId}/offers`, {
        offeredUnitPrice: offerPrice,
        quantity: Number(offerQty),
        buyerMessage: offerMessage,
      });
      toast.success("Price offer sent to seller! Track it under My Offers.");
      setOfferMessage("");
    } catch (err) {
      toast.error(extractErrorMessage(err, "Failed to submit offer"));
    } finally {
      setSubmittingOffer(false);
    }
  };

  return (
    <div className="max-w-6xl mx-auto lg:px-8 sm:px-6 px-4 py-10">
      <Link
        to="/products"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#0F766E] hover:underline mb-6"
      >
        <FaArrowLeft /> Back to Marketplace
      </Link>

      <div className="bg-white border border-slate-200 rounded-2xl shadow-xs overflow-hidden grid grid-cols-1 lg:grid-cols-2 gap-8 p-6 sm:p-8">
        <div className="bg-slate-100 rounded-xl overflow-hidden aspect-[4/3] flex items-center justify-center">
          <img
            src={resolveImageUrl(product.image)}
            alt={product.productName}
            className="w-full h-full object-cover"
          />
        </div>

        <div className="flex flex-col justify-between space-y-6">
          <div className="space-y-4">
            <div className="flex flex-wrap items-center gap-2">
              <span className="px-2.5 py-1 rounded-md bg-teal-50 text-[#0F766E] text-xs font-semibold">
                {product.categoryName}
              </span>
              <span className="px-2.5 py-1 rounded-md bg-slate-100 text-slate-700 text-xs font-semibold">
                Condition: {product.condition}
              </span>
              <span className="px-2.5 py-1 rounded-md bg-slate-100 text-slate-600 text-xs font-mono">
                {product.publicId}
              </span>
            </div>

            <h1 className="text-2xl sm:text-3xl font-bold text-slate-900">
              {product.productName}
            </h1>

            <div className="flex items-baseline gap-3">
              <span className="text-3xl font-extrabold text-slate-900">
                {formatPrice(product.specialPrice ?? product.price)}
              </span>
              {hasDiscount && (
                <>
                  <span className="text-base text-slate-400 line-through">
                    {formatPrice(product.price)}
                  </span>
                  <span className="px-2 py-0.5 rounded bg-amber-100 text-amber-800 text-xs font-bold">
                    {Number(product.discount).toFixed(0)}% OFF
                  </span>
                </>
              )}
            </div>

            <p className="text-sm text-slate-700 leading-relaxed">{product.description}</p>

            {/* Seller Information */}
            <div className="p-4 rounded-xl bg-slate-50 border border-slate-200 flex items-center justify-between">
              <div>
                <div className="text-xs uppercase tracking-wider font-semibold text-slate-500">
                  Listed by Individual Seller
                </div>
                <div className="text-sm font-bold text-slate-900 flex items-center gap-1.5 mt-1">
                  <FaStore className="text-[#0F766E]" />
                  {product.storeName}
                </div>
                <div className="text-xs text-slate-600 flex items-center gap-1 mt-0.5">
                  <FaMapMarkerAlt className="text-slate-400" />
                  {product.storeCity} · Store ID: {product.storeId}
                </div>
              </div>
              <div className={`text-xs font-bold px-3 py-1 rounded-full ${available ? "bg-emerald-100 text-emerald-800" : "bg-rose-100 text-rose-800"}`}>
                {available ? `${product.quantity} Available` : "Out of Stock"}
              </div>
            </div>

            {/* Direct Purchase Controls */}
            {isBuyer && (
              <div className="flex flex-wrap items-center gap-3 pt-2">
                <div className="flex items-center border border-slate-300 rounded-lg bg-white">
                  <button
                    type="button"
                    onClick={() => setQty((q) => Math.max(1, q - 1))}
                    className="px-3 py-2 text-slate-700 font-bold hover:bg-slate-100"
                  >
                    -
                  </button>
                  <span className="px-4 py-2 text-sm font-semibold">{qty}</span>
                  <button
                    type="button"
                    onClick={() => setQty((q) => Math.min(product.quantity, q + 1))}
                    className="px-3 py-2 text-slate-700 font-bold hover:bg-slate-100"
                  >
                    +
                  </button>
                </div>

                <button
                  type="button"
                  disabled={!available}
                  onClick={handleAddToCart}
                  className="flex-1 inline-flex items-center justify-center gap-2 bg-[#0F766E] hover:bg-[#0D9488] disabled:bg-slate-300 text-white font-semibold py-2.5 px-6 rounded-lg transition cursor-pointer"
                >
                  <FaShoppingCart />
                  {available ? "Add to Cart" : "Out of Stock"}
                </button>
              </div>
            )}
          </div>

          {/* C2C Offer / Negotiation Module */}
          {isBuyer && available && (
            <form
              onSubmit={handleOfferSubmit}
              className="border-t border-slate-200 pt-5 space-y-3"
            >
              <div className="flex items-center gap-2 text-sm font-bold text-slate-900">
                <FaHandshake className="text-[#0F766E]" />
                <span>Make a C2C Price Offer to Seller</span>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                <div>
                  <label className="text-[11px] font-semibold text-slate-600">Offer Price (PKR)</label>
                  <input
                    type="number"
                    min="1"
                    step="1"
                    required
                    value={offerPrice}
                    onChange={(e) => setOfferPrice(e.target.value)}
                    className="w-full border border-slate-300 rounded-md px-3 py-1.5 text-sm mt-1"
                  />
                </div>
                <div>
                  <label className="text-[11px] font-semibold text-slate-600">Quantity</label>
                  <input
                    type="number"
                    min="1"
                    max={product.quantity}
                    required
                    value={offerQty}
                    onChange={(e) => setOfferQty(e.target.value)}
                    className="w-full border border-slate-300 rounded-md px-3 py-1.5 text-sm mt-1"
                  />
                </div>
                <div className="flex items-end">
                  <button
                    type="submit"
                    disabled={submittingOffer}
                    className="w-full bg-[#0F2942] hover:bg-[#1E3A5F] text-white text-sm font-semibold py-2 px-3 rounded-md transition"
                  >
                    {submittingOffer ? "Sending..." : "Send Offer"}
                  </button>
                </div>
              </div>
              <input
                type="text"
                maxLength={250}
                placeholder="Optional note to seller (e.g., cash pickup or bulk offer)..."
                value={offerMessage}
                onChange={(e) => setOfferMessage(e.target.value)}
                className="w-full border border-slate-300 rounded-md px-3 py-1.5 text-xs"
              />
            </form>
          )}
        </div>
      </div>
    </div>
  );
};

export default ProductDetail;
