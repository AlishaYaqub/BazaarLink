import React, { useEffect } from "react";
import InputField from "../shared/InputField";
import { useForm } from "react-hook-form";
import { FaAddressCard } from "react-icons/fa";
import { useDispatch, useSelector } from "react-redux";
import Spinners from "../shared/Spinners";
import toast from "react-hot-toast";
import { addUpdateUserAddress } from "../../store/actions";

const AddAddressForm = ({ address, setOpenAddressModal }) => {
  const dispatch = useDispatch();
  const { btnLoader } = useSelector((state) => state.errors);
  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm({
    mode: "onTouched",
    defaultValues: {
      country: "Pakistan",
    },
  });

  const onSaveAddressHandler = async (data) => {
    dispatch(addUpdateUserAddress(data, toast, address?.addressId, setOpenAddressModal));
  };

  useEffect(() => {
    if (address?.addressId) {
      setValue("recipientName", address?.recipientName || "");
      setValue("phone", address?.phone || "");
      setValue("street", address?.street || "");
      setValue("buildingName", address?.buildingName || "");
      setValue("city", address?.city || "");
      setValue("state", address?.state || "");
      setValue("postalCode", address?.postalCode || "");
      setValue("country", address?.country || "Pakistan");
    }
  }, [address, setValue]);

  return (
    <form onSubmit={handleSubmit(onSaveAddressHandler)} className="space-y-3">
      <div className="flex items-center gap-2 font-bold text-lg text-slate-900 pb-2 border-b border-slate-200">
        <FaAddressCard className="text-[#0F766E]" />
        <span>{!address?.addressId ? "Add Delivery Address" : "Update Delivery Address"}</span>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <InputField
          label="Recipient Name"
          required
          id="recipientName"
          type="text"
          message="*Recipient name is required"
          placeholder="e.g. Ayesha Khan"
          register={register}
          errors={errors}
        />
        <InputField
          label="Phone Number"
          required
          id="phone"
          type="text"
          message="*Phone number is required"
          placeholder="+923001234567"
          register={register}
          errors={errors}
        />
      </div>

      <InputField
        label="Street Address"
        required
        id="street"
        type="text"
        message="*Street address is required"
        placeholder="House 12, Street 4, Sector F-10/3"
        register={register}
        errors={errors}
      />

      <InputField
        label="Building / Area (Optional)"
        id="buildingName"
        type="text"
        placeholder="Apartment / Plaza / Landmark"
        register={register}
        errors={errors}
      />

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <InputField
          label="City"
          required
          id="city"
          type="text"
          message="*City is required"
          placeholder="Rawalpindi / Lahore / Karachi"
          register={register}
          errors={errors}
        />
        <InputField
          label="Province / State"
          required
          id="state"
          type="text"
          message="*Province is required"
          placeholder="Punjab / Sindh / ICT / KPK"
          register={register}
          errors={errors}
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <InputField
          label="Postal Code"
          required
          id="postalCode"
          type="text"
          message="*Postal code is required"
          placeholder="46000"
          register={register}
          errors={errors}
        />
        <InputField
          label="Country"
          required
          id="country"
          type="text"
          message="*Country is required"
          placeholder="Pakistan"
          register={register}
          errors={errors}
        />
      </div>

      <button
        disabled={btnLoader}
        className="w-full bg-[#0F766E] hover:bg-[#0D9488] text-white font-semibold px-4 py-2.5 rounded-lg mt-2 flex items-center justify-center gap-2 transition cursor-pointer"
        type="submit"
      >
        {btnLoader ? (
          <>
            <Spinners /> Saving...
          </>
        ) : (
          "Save Address"
        )}
      </button>
    </form>
  );
};

export default AddAddressForm;
