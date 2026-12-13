import React from "react";
import { FaCheckCircle, FaEdit, FaPhone, FaTrash, FaUser } from "react-icons/fa";
import { MdLocationOn } from "react-icons/md";
import { useDispatch, useSelector } from "react-redux";
import { selectUserCheckoutAddress } from "../../store/actions";

const AddressList = ({ addresses, setSelectedAddress, setOpenAddressModal, setOpenDeleteModal }) => {
  const dispatch = useDispatch();
  const { selectedUserCheckoutAddress } = useSelector((state) => state.auth);

  const onEditButtonHandler = (e, addr) => {
    e.stopPropagation();
    setSelectedAddress(addr);
    setOpenAddressModal(true);
  };

  const onDeleteButtonHandler = (e, addr) => {
    e.stopPropagation();
    setSelectedAddress(addr);
    setOpenDeleteModal(true);
  };

  const handleAddressSelection = (addr) => {
    dispatch(selectUserCheckoutAddress(addr));
  };

  return (
    <div className="space-y-3">
      {(addresses || []).map((address) => {
        const isSelected = selectedUserCheckoutAddress?.addressId === address.addressId;
        return (
          <div
            key={address.addressId}
            onClick={() => handleAddressSelection(address)}
            className={`p-4 border rounded-xl cursor-pointer relative transition ${
              isSelected
                ? "bg-teal-50/70 border-[#0F766E] shadow-xs"
                : "bg-white border-slate-200 hover:border-slate-300"
            }`}
          >
            <div className="space-y-1 pr-14 text-sm">
              <div className="flex items-center gap-2 font-bold text-slate-900">
                <FaUser size={13} className="text-[#0F766E]" />
                <span>{address.recipientName}</span>
                {address.publicId && (
                  <span className="text-[11px] font-mono px-1.5 py-0.5 rounded bg-slate-100 text-slate-600">
                    {address.publicId}
                  </span>
                )}
                {isSelected && <FaCheckCircle className="text-[#0F766E]" />}
              </div>

              <div className="flex items-center gap-2 text-slate-600 text-xs">
                <FaPhone size={12} className="text-slate-400" />
                <span>{address.phone}</span>
              </div>

              <div className="flex items-start gap-2 text-slate-700 text-xs pt-0.5">
                <MdLocationOn size={15} className="text-slate-400 shrink-0 mt-0.5" />
                <span>
                  {address.street}
                  {address.buildingName ? `, ${address.buildingName}` : ""}, {address.city},{" "}
                  {address.state} {address.postalCode}, {address.country}
                </span>
              </div>
            </div>

            <div className="flex gap-3 absolute top-4 right-4">
              <button
                type="button"
                onClick={(e) => onEditButtonHandler(e, address)}
                className="text-slate-500 hover:text-[#0F766E] cursor-pointer"
                aria-label="Edit address"
              >
                <FaEdit size={16} />
              </button>
              <button
                type="button"
                onClick={(e) => onDeleteButtonHandler(e, address)}
                className="text-slate-500 hover:text-rose-600 cursor-pointer"
                aria-label="Delete address"
              >
                <FaTrash size={15} />
              </button>
            </div>
          </div>
        );
      })}
    </div>
  );
};

export default AddressList;
