import React, { useState } from "react";
import { MdAddShoppingCart } from "react-icons/md";
import { useDispatch, useSelector } from "react-redux";
import { DataGrid } from "@mui/x-data-grid";
import { FaBoxOpen } from "react-icons/fa";
import toast from "react-hot-toast";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";
import Loader from "../../shared/Loader";
import ErrorPage from "../../shared/ErrorPage";
import { adminProductTableColumn } from "../../helper/tableColumn";
import { useDashboardProductFilter } from "../../../hooks/useProductFilter";
import Modal from "../../shared/Modal";
import AddProductForm from "./AddProductForm";
import DeleteModal from "../../shared/DeleteModal";
import { dashboardProductsAction, deleteProduct } from "../../../store/actions";
import ImageUploadForm from "./ImageUploadForm";
import ProductViewModal from "../../shared/ProductViewModal";
import { getEffectiveRole } from "../../../utils/role";
import api, { extractErrorMessage } from "../../../api/api";

const AdminProducts = () => {
  const { products, pagination } = useSelector((state) => state.products);
  const { isLoading, errorMessage } = useSelector((state) => state.errors);
  const { user } = useSelector((state) => state.auth);
  const isAdmin = getEffectiveRole(user) === "ADMIN";

  const dispatch = useDispatch();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const pathname = useLocation().pathname;
  const currentPage = (pagination?.pageNumber ?? 0) + 1;

  const [selectedProduct, setSelectedProduct] = useState(null);
  const [openUpdateModal, setOpenUpdateModal] = useState(false);
  const [openAddModal, setOpenAddModal] = useState(false);
  const [openDeleteModal, setOpenDeleteModal] = useState(false);
  const [openProductViewModal, setOpenProductViewModal] = useState(false);
  const [openImageUploadModal, setOpenImageUploadModal] = useState(false);
  const [openModerateModal, setOpenModerateModal] = useState(false);
  const [moderateActive, setModerateActive] = useState(true);
  const [moderateReason, setModerateReason] = useState("");
  const [loader, setLoader] = useState(false);

  useDashboardProductFilter();

  const tableRecords = (products || []).map((item) => ({
    id: item.productId,
    publicId: item.publicId,
    productName: item.productName,
    description: item.description,
    discount: item.discount,
    image: item.image,
    price: item.price,
    quantity: item.quantity,
    specialPrice: item.specialPrice,
    condition: item.condition,
    active: item.active,
    featured: item.featured,
    moderationReason: item.moderationReason,
    storeName: item.storeName,
    storeCity: item.storeCity,
    storeId: item.storeId,
    categoryId: item.categoryId,
  }));

  const refreshProducts = () => {
    const pageNum = Math.max(0, Number(searchParams.get("page") || 1) - 1);
    dispatch(dashboardProductsAction(`pageNumber=${pageNum}&pageSize=12`, isAdmin));
  };

  const handleEdit = (product) => {
    setSelectedProduct(product);
    setOpenUpdateModal(true);
  };

  const handleDelete = (product) => {
    setSelectedProduct(product);
    setOpenDeleteModal(true);
  };

  const handleImageUpload = (product) => {
    setSelectedProduct(product);
    setOpenImageUploadModal(true);
  };

  const handleProductView = (product) => {
    setSelectedProduct(product);
    setOpenProductViewModal(true);
  };

  const handleToggleStatusOrModerate = async (product) => {
    if (isAdmin) {
      setSelectedProduct(product);
      setModerateActive(product.active === false);
      setModerateReason(product.moderationReason || "");
      setOpenModerateModal(true);
      return;
    }

    try {
      setLoader(true);
      const nextActive = product.active === false;
      await api.patch(`/seller/products/${product.id}/status`, { active: nextActive });
      toast.success(nextActive ? "Listing activated" : "Listing paused");
      refreshProducts();
    } catch (err) {
      toast.error(extractErrorMessage(err, "Could not update listing status"));
    } finally {
      setLoader(false);
    }
  };

  const submitModeration = async (e) => {
    e.preventDefault();
    if (!selectedProduct) return;
    try {
      setLoader(true);
      await api.patch(`/admin/products/${selectedProduct.id}/moderate`, {
        active: moderateActive,
        reason: moderateReason || (moderateActive ? "Approved by administrator" : "Deactivated by administrator"),
      });
      toast.success(`Listing ${selectedProduct.publicId || selectedProduct.id} moderation saved`);
      setOpenModerateModal(false);
      refreshProducts();
    } catch (err) {
      toast.error(extractErrorMessage(err, "Moderation update failed"));
    } finally {
      setLoader(false);
    }
  };

  const handlePaginationChange = (paginationModel) => {
    const page = paginationModel.page + 1;
    const params = new URLSearchParams(searchParams);
    params.set("page", page.toString());
    navigate(`${pathname}?${params.toString()}`);
  };

  const onDeleteHandler = () => {
    dispatch(
      deleteProduct(setLoader, selectedProduct?.id, toast, setOpenDeleteModal, isAdmin)
    );
  };

  if (errorMessage) return <ErrorPage message={errorMessage} />;

  const emptyProduct = !products || products.length === 0;

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-4 bg-white p-5 rounded-xl border border-slate-200 shadow-xs">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            {isAdmin ? "Products Moderation" : "My Store Listings"}
          </h1>
          <p className="text-xs text-slate-500 mt-0.5">
            {isAdmin
              ? "Review, edit, feature, or deactivate C2C marketplace listings across all stores"
              : `Manage inventory, pricing (PKR), condition, and images for ${user?.storeName || "your store"}`}
          </p>
        </div>

        <button
          onClick={() => {
            setSelectedProduct(null);
            setOpenAddModal(true);
          }}
          className="bg-[#0F766E] hover:bg-[#0d655e] text-white font-semibold py-2 px-4 flex items-center gap-2 rounded-lg shadow-xs text-sm cursor-pointer"
        >
          <MdAddShoppingCart className="text-lg" />
          Add Listing
        </button>
      </div>

      {isLoading ? (
        <Loader />
      ) : emptyProduct ? (
        <div className="bg-white border border-slate-200 rounded-xl flex flex-col items-center justify-center text-slate-600 py-14">
          <FaBoxOpen size={44} className="mb-3 text-slate-400" />
          <h2 className="text-xl font-semibold text-slate-800">No Listings Created Yet</h2>
          <p className="text-sm text-slate-500 mt-1">
            Use &ldquo;Add Listing&rdquo; to publish a product to BazaarLink.
          </p>
        </div>
      ) : (
        <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-xs w-full overflow-x-auto">
          <DataGrid
            className="w-full"
            rows={tableRecords}
            columns={adminProductTableColumn(
              handleEdit,
              handleDelete,
              handleImageUpload,
              handleProductView,
              handleToggleStatusOrModerate,
              isAdmin
            )}
            paginationMode="server"
            rowCount={pagination?.totalElements || 0}
            paginationModel={{
              pageSize: pagination?.pageSize || 12,
              page: Math.max(0, currentPage - 1),
            }}
            onPaginationModelChange={handlePaginationChange}
            disableRowSelectionOnClick
            disableColumnResize
            autoHeight
            pageSizeOptions={[pagination?.pageSize || 12]}
          />
        </div>
      )}

      <Modal
        open={openUpdateModal || openAddModal}
        setOpen={openUpdateModal ? setOpenUpdateModal : setOpenAddModal}
        title={openUpdateModal ? "Update Listing" : "Create New Listing"}
      >
        <AddProductForm
          setOpen={openUpdateModal ? setOpenUpdateModal : setOpenAddModal}
          product={selectedProduct}
          update={openUpdateModal}
        />
      </Modal>

      <Modal
        open={openImageUploadModal}
        setOpen={setOpenImageUploadModal}
        title={`Upload Listing Image (${selectedProduct?.publicId || ""})`}
      >
        <ImageUploadForm setOpen={setOpenImageUploadModal} product={selectedProduct} />
      </Modal>

      <Modal
        open={openModerateModal}
        setOpen={setOpenModerateModal}
        title={`Moderate Listing (${selectedProduct?.publicId || ""})`}
      >
        <form onSubmit={submitModeration} className="py-5 space-y-4">
          <p className="text-sm text-slate-700 font-medium">{selectedProduct?.productName}</p>
          <div className="space-y-1">
            <label className="text-xs font-semibold text-slate-700">Moderation Decision</label>
            <select
              value={moderateActive ? "true" : "false"}
              onChange={(e) => setModerateActive(e.target.value === "true")}
              className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
            >
              <option value="true">Approve / Keep Active</option>
              <option value="false">Deactivate (Hide from Public Marketplace)</option>
            </select>
          </div>
          <div className="space-y-1">
            <label className="text-xs font-semibold text-slate-700">Audit Reason</label>
            <textarea
              rows={3}
              value={moderateReason}
              onChange={(e) => setModerateReason(e.target.value)}
              placeholder="Document reason for moderation audit log"
              className="w-full border border-slate-300 rounded-lg px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setOpenModerateModal(false)}
              className="border border-slate-300 text-slate-700 px-4 py-2 rounded-lg text-sm cursor-pointer"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={loader}
              className="bg-[#0F2942] hover:bg-slate-800 text-white px-4 py-2 rounded-lg text-sm font-semibold cursor-pointer disabled:opacity-50"
            >
              {loader ? "Saving..." : "Apply Decision"}
            </button>
          </div>
        </form>
      </Modal>

      <DeleteModal
        open={openDeleteModal}
        setOpen={setOpenDeleteModal}
        loader={loader}
        title="Delete or Deactivate Listing"
        onDeleteHandler={onDeleteHandler}
      />

      <ProductViewModal
        open={openProductViewModal}
        setOpen={setOpenProductViewModal}
        product={selectedProduct}
      />
    </div>
  );
};

export default AdminProducts;
