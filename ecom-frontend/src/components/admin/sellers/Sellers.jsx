import React, { useState } from "react";
import { useSelector } from "react-redux";
import { MdPersonAdd } from "react-icons/md";

import SellerTable from "./SellerTable";
import ErrorPage from "../../shared/ErrorPage";
import Loader from "../../shared/Loader";
import Modal from "../../shared/Modal";
import AddSellerForm from "./AddSellerForm";
import useSellerFilter from "./useSellerFilter";

const Sellers = () => {
  const [openModal, setOpenModal] = useState(false);
  const { sellers, pagination } = useSelector((state) => state.seller);
  const { isLoading, errorMessage } = useSelector((state) => state.errors);

  // Calling the `useSellerFilter` custom hook to fetch sellers and pagination based on the current URL parameters.
  useSellerFilter();

  const emptySellers = !sellers || sellers?.length === 0;

  if (errorMessage) {
    return <ErrorPage message={errorMessage} />;
  }

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Registered Sellers &amp; Stores</h1>
          <p className="text-xs text-slate-500 mt-0.5">
            Individual Pakistani C2C seller accounts and isolated store tenants
          </p>
        </div>
        <button
          onClick={() => setOpenModal(true)}
          className="bg-[#0F766E] hover:bg-[#0d655e] text-white font-semibold py-2 px-4 flex items-center gap-2 rounded-lg shadow-xs text-sm cursor-pointer"
        >
          <MdPersonAdd className="text-lg" />
          Add Seller &amp; Store
        </button>
      </div>

      {isLoading ? (
        <Loader />
      ) : (
        <>
          {emptySellers ? (
            <>
              <div className="flex flex-col items-center justify-center text-gray-600 py-10">
                <h2 className="text-2xl font-semibold">
                  No Seller Created Yet
                </h2>
              </div>
            </>
          ) : (
            <SellerTable sellers={sellers} pagination={pagination} />
          )}
        </>
      )}

      <Modal open={openModal} setOpen={setOpenModal} title="Add New Seller &amp; Store">
        <AddSellerForm setOpen={setOpenModal} />
      </Modal>
    </div>
  );
};

export default Sellers;