import React, { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { useDispatch, useSelector } from "react-redux";
import toast from "react-hot-toast";
import InputField from "../../shared/InputField";
import {
  addNewProductFromDashboard,
  fetchCategories,
  updateProductFromDashboard,
} from "../../../store/actions";
import Spinners from "../../shared/Spinners";
import SelectTextField from "../../shared/SelectTextField";
import Skeleton from "../../shared/Skeleton";
import ErrorPage from "../../shared/ErrorPage";
import api from "../../../api/api";
import { getEffectiveRole } from "../../../utils/role";
import { formatPrice } from "../../../utils/formatPrice";

const CONDITION_OPTIONS = [
  { value: "NEW", label: "New" },
  { value: "LIKE_NEW", label: "Like New" },
  { value: "USED", label: "Used" },
  { value: "REFURBISHED", label: "Refurbished" },
];

const AddProductForm = ({ setOpen, product, update = false }) => {
  const [loader, setLoader] = useState(false);
  const [selectedCategory, setSelectedCategory] = useState(null);
  const [stores, setStores] = useState([]);
  const [selectedStoreId, setSelectedStoreId] = useState("");
  const { categories } = useSelector((state) => state.products);
  const { categoryLoader, errorMessage } = useSelector((state) => state.errors);
  const { user } = useSelector((state) => state.auth);
  const isAdmin = getEffectiveRole(user) === "ADMIN";

  const dispatch = useDispatch();
  const {
    register,
    handleSubmit,
    reset,
    setValue,
    watch,
    formState: { errors },
  } = useForm({
    mode: "onTouched",
    defaultValues: {
      condition: "NEW",
      discount: 0,
      featured: false,
    },
  });

  const watchedPrice = Number(watch("price") || 0);
  const watchedDiscount = Math.min(90, Math.max(0, Number(watch("discount") || 0)));
  const previewSpecialPrice =
    watchedPrice > 0 ? watchedPrice * (1 - watchedDiscount / 100) : 0;

  useEffect(() => {
    if (update && product) {
      setValue("productName", product?.productName || "");
      setValue("price", product?.price ?? "");
      setValue("quantity", product?.quantity ?? 0);
      setValue("discount", product?.discount ?? 0);
      setValue("condition", product?.condition || "NEW");
      setValue("featured", Boolean(product?.featured));
      setValue("description", product?.description || "");
    }
  }, [update, product, setValue]);

  useEffect(() => {
    if (!update) {
      dispatch(fetchCategories());
      if (isAdmin) {
        api
          .get("/auth/sellers?pageNumber=0&pageSize=50")
          .then((res) => {
            const list = res.data?.content || [];
            setStores(list);
            const firstWithStore = list.find((s) => s.storeId);
            if (firstWithStore) setSelectedStoreId(firstWithStore.storeId);
          })
          .catch(() => {});
      }
    }
  }, [dispatch, update, isAdmin]);

  useEffect(() => {
    if (!categoryLoader && categories?.length > 0 && !selectedCategory) {
      setSelectedCategory(categories[0]);
    }
  }, [categories, categoryLoader, selectedCategory]);

  const saveProductHandler = (data) => {
    const payload = {
      productName: data.productName?.trim(),
      price: Number(data.price),
      quantity: Number(data.quantity),
      discount: Number(data.discount || 0),
      condition: data.condition || "NEW",
      featured: Boolean(data.featured),
      description: data.description?.trim(),
    };

    if (!update) {
      if (!selectedCategory?.categoryId) {
        toast.error("Please select a category.");
        return;
      }
      if (isAdmin && !selectedStoreId) {
        toast.error("Please select a seller store.");
        return;
      }
      const sendData = {
        ...payload,
        categoryId: selectedCategory.categoryId,
        ...(isAdmin ? { storeId: selectedStoreId } : {}),
      };
      dispatch(
        addNewProductFromDashboard(sendData, toast, reset, setLoader, setOpen, isAdmin)
      );
    } else {
      const sendData = {
        ...payload,
        id: product.id,
      };
      dispatch(
        updateProductFromDashboard(sendData, toast, reset, setLoader, setOpen, isAdmin)
      );
    }
  };

  if (categoryLoader) return <Skeleton />;
  if (errorMessage) return <ErrorPage message={errorMessage} />;

  return (
    <div className="py-5">
      <form className="space-y-4" onSubmit={handleSubmit(saveProductHandler)}>
        <div className="flex md:flex-row flex-col gap-4 w-full">
          <InputField
            label="Product Name"
            required
            id="productName"
            type="text"
            message="*Product Name is required"
            register={register}
            placeholder="e.g. Samsung Galaxy S24 (PTA Approved)"
            errors={errors}
          />

          {!update && categories?.length > 0 && (
            <SelectTextField
              label="Category"
              select={selectedCategory || categories[0]}
              setSelect={setSelectedCategory}
              lists={categories}
            />
          )}
        </div>

        {!update && isAdmin && (
          <div className="flex flex-col gap-1 w-full">
            <label className="font-semibold text-sm text-slate-800">Seller Store</label>
            <select
              value={selectedStoreId}
              onChange={(e) => setSelectedStoreId(e.target.value)}
              className="px-3 py-2 border border-slate-400 rounded-md text-sm bg-white text-slate-800"
            >
              {stores
                .filter((s) => s.storeId)
                .map((s) => (
                  <option key={s.storeId} value={s.storeId}>
                    {s.storeName} ({s.storeId}) — {s.storeCity || "Pakistan"}
                  </option>
                ))}
            </select>
          </div>
        )}

        <div className="flex md:flex-row flex-col gap-4 w-full">
          <InputField
            label="Price (PKR)"
            required
            id="price"
            type="number"
            message="*Valid PKR price is required"
            placeholder="e.g. 2500"
            register={register}
            errors={errors}
          />

          <InputField
            label="Stock Quantity"
            required
            id="quantity"
            type="number"
            message="*Quantity is required"
            register={register}
            placeholder="e.g. 10"
            errors={errors}
          />
        </div>

        <div className="flex md:flex-row flex-col gap-4 w-full items-start">
          <InputField
            label="Discount (%)"
            id="discount"
            type="number"
            message=""
            placeholder="0 to 90"
            register={register}
            errors={errors}
          />

          <div className="flex flex-col gap-1 w-full">
            <label className="font-semibold text-sm text-slate-800">Condition</label>
            <select
              {...register("condition")}
              className="px-3 py-2.5 border border-slate-700 rounded-md text-sm bg-white text-slate-800"
            >
              {CONDITION_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div className="rounded-lg bg-slate-50 border border-slate-200 px-3.5 py-2.5 flex items-center justify-between text-xs text-slate-700">
          <span>
            Server-computed effective sale price:{" "}
            <strong className="text-[#0F766E]">{formatPrice(previewSpecialPrice)}</strong>
          </span>
          {isAdmin && (
            <label className="flex items-center gap-2 font-medium cursor-pointer">
              <input type="checkbox" {...register("featured")} />
              Featured on Homepage
            </label>
          )}
        </div>

        <div className="flex flex-col gap-1.5 w-full">
          <label className="font-semibold text-sm text-slate-800">Description</label>
          <textarea
            rows={4}
            placeholder="Describe item condition, PTA status, warranty, or included accessories..."
            className={`px-3 py-2 w-full border outline-hidden bg-transparent text-sm text-slate-800 rounded-md ${
              errors["description"]?.message ? "border-red-500" : "border-slate-700"
            }`}
            maxLength={500}
            {...register("description", {
              required: { value: true, message: "Description is required" },
            })}
          />
          {errors["description"]?.message && (
            <p className="text-xs font-semibold text-red-600">{errors["description"]?.message}</p>
          )}
        </div>

        <div className="flex w-full justify-between items-center pt-4 border-t border-slate-200">
          <button
            disabled={loader}
            onClick={() => setOpen(false)}
            type="button"
            className="border border-slate-300 text-slate-700 hover:bg-slate-50 py-2 px-4 rounded-md text-sm font-medium cursor-pointer"
          >
            Cancel
          </button>

          <button
            disabled={loader}
            type="submit"
            className="bg-[#0F2942] hover:bg-slate-800 text-white py-2 px-5 rounded-md text-sm font-semibold cursor-pointer disabled:opacity-60"
          >
            {loader ? (
              <div className="flex gap-2 items-center">
                <Spinners /> Saving...
              </div>
            ) : update ? (
              "Update Listing"
            ) : (
              "Create Listing"
            )}
          </button>
        </div>
      </form>
    </div>
  );
};

export default AddProductForm;
