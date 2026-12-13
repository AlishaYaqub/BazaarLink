import { DataGrid } from "@mui/x-data-grid";
import { useState } from "react";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { adminOrderTableColumn, sellerOrderTableColumn } from "../../helper/tableColumn";
import Modal from "../../shared/Modal";
import UpdateOrderForm from "./UpdateOrderForm";

const OrderTable = ({ adminOrder, pagination, isAdmin = false }) => {
  const [updateOpenModal, setUpdateOpenModal] = useState(false);
  const [selectedOrderId, setSelectedOrderId] = useState(null);
  const [loader, setLoader] = useState(false);

  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const pathname = useLocation().pathname;
  const currentPage = (pagination?.pageNumber ?? 0) + 1;

  const tableRecords = (adminOrder || []).map((item) => {
    const items = item.items || [];
    const itemsSummary =
      items.length > 0
        ? `${items.length} item(s): ${items.map((it) => it.fulfilmentStatus).join(", ")}`
        : "0 items";

    return {
      id: item.orderId,
      customerEmail: item.customer?.email || item.customer?.customerId || "-",
      totalAmount: item.totalAmount,
      sellerSubtotal: item.sellerSubtotal,
      paymentInfo: item.payment ? `${item.payment.method} · ${item.payment.status}` : "-",
      shippingDestination: item.shippingAddress
        ? `${item.shippingAddress.recipientName || ""} · ${item.shippingAddress.city || ""}`
        : "-",
      status: item.status,
      itemsSummary,
      date: item.createdAt,
      raw: item,
    };
  });

  const handlePaginationChange = (paginationModel) => {
    const page = paginationModel.page + 1;
    const params = new URLSearchParams(searchParams);
    params.set("page", page.toString());
    navigate(`${pathname}?${params.toString()}`);
  };

  const handleEdit = (row) => {
    setSelectedOrderId(row.id);
    setUpdateOpenModal(true);
  };

  const liveSelectedOrder =
    (adminOrder || []).find((o) => o.orderId === selectedOrderId) || null;

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-4 shadow-xs">
      <div className="w-full overflow-x-auto">
        <DataGrid
          className="w-full"
          rows={tableRecords}
          columns={
            isAdmin
              ? adminOrderTableColumn(handleEdit)
              : sellerOrderTableColumn(handleEdit)
          }
          paginationMode="server"
          rowCount={pagination?.totalElements || 0}
          paginationModel={{
            pageSize: pagination?.pageSize || 20,
            page: Math.max(0, currentPage - 1),
          }}
          onPaginationModelChange={handlePaginationChange}
          disableRowSelectionOnClick
          disableColumnResize
          autoHeight
          pageSizeOptions={[pagination?.pageSize || 20]}
        />
      </div>

      <Modal
        open={updateOpenModal}
        setOpen={setUpdateOpenModal}
        title={isAdmin ? `Manage Order ${selectedOrderId || ""}` : `Fulfil Order ${selectedOrderId || ""}`}
      >
        {liveSelectedOrder ? (
          <UpdateOrderForm
            setOpen={setUpdateOpenModal}
            order={liveSelectedOrder}
            loader={loader}
            setLoader={setLoader}
            isAdmin={isAdmin}
          />
        ) : (
          <p className="py-8 text-sm text-slate-500">Order record not found on current page.</p>
        )}
      </Modal>
    </div>
  );
};

export default OrderTable;
