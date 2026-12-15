package com.perpusku.app

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.perpusku.app.databinding.ItemAnggotaBinding
import com.perpusku.app.databinding.ItemBookBinding
import com.perpusku.app.databinding.ItemLoanBinding

class BookAdapter(
    private var items: List<Buku>,
    private val isAdmin: Boolean = false,
    private val onClick: (Buku) -> Unit = {},
    private val onEdit: ((Buku) -> Unit)? = null,
    private val onDelete: ((Buku) -> Unit)? = null
) : RecyclerView.Adapter<BookAdapter.VH>() {

    class VH(val b: ItemBookBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(list: List<Buku>) { items = list; notifyDataSetChanged() }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemBookBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val b = items[i]
        h.b.tvJudul.text = b.judul
        h.b.tvPenerbit.text = b.penerbit
        h.b.tvStok.text = "Stok: ${b.stok}"
        h.b.ivCover.setCover(b.id_buku)
        val initials = b.judul.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
        h.b.tvCoverInitial.text = initials.ifEmpty { "BK" }

        if (isAdmin) {
            h.b.ivChevron.visibility = View.GONE
            h.b.layoutAdminActions.visibility = View.VISIBLE
            h.b.btnEdit.setOnClickListener { onEdit?.invoke(b) }
            h.b.btnDelete.setOnClickListener { onDelete?.invoke(b) }
        } else {
            h.b.ivChevron.visibility = View.VISIBLE
            h.b.layoutAdminActions.visibility = View.GONE
            h.b.root.setOnClickListener { onClick(b) }
        }
    }
}

class LoanAdapter(
    private var items: List<Peminjaman>,
    private val isAdmin: Boolean = false,
    private val onApprove: ((Peminjaman) -> Unit)? = null,
    private val onReject: ((Peminjaman) -> Unit)? = null,
    private val onClick: ((Peminjaman) -> Unit)? = null,
    private val onPayDenda: ((Peminjaman) -> Unit)? = null
) : RecyclerView.Adapter<LoanAdapter.VH>() {

    class VH(val b: ItemLoanBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(list: List<Peminjaman>) { items = list; notifyDataSetChanged() }

    fun updateItemStatus(idPeminjaman: Int, newStatus: String) {
        items = items.map { if (it.id_peminjaman == idPeminjaman) it.copy(status = newStatus) else it }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemLoanBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val l = items[i]
        h.itemView.setOnClickListener { onClick?.invoke(l) }
        h.b.tvJudul.text = l.judul
        val peminjam = l.nama ?: l.nama_peminjam ?: l.username
        if (!peminjam.isNullOrEmpty()) {
            h.b.tvPeminjam.visibility = View.VISIBLE
            h.b.tvPeminjam.text = "Peminjam: $peminjam"
        } else {
            h.b.tvPeminjam.visibility = View.GONE
        }
        h.b.tvTanggal.text = "Dipinjam: ${l.tanggal_pinjam}"
        val denda = l.calculateDenda()
        if (denda > 0) {
            h.b.tvTempo.text = "Jatuh tempo: ${l.tanggal_kembali} (Terlambat! Denda: Rp $denda)"
            h.b.tvTempo.setTextColor(Color.RED)
            h.b.tvStatus.text = "Terlambat"
            h.b.btnBayarDenda.visibility = View.VISIBLE
            h.b.btnBayarDenda.setOnClickListener { onPayDenda?.invoke(l) }
        } else {
            h.b.tvTempo.text = if (l.tanggal_kembali != null) "Jatuh tempo: ${l.tanggal_kembali}" else ""
            h.b.tvTempo.setTextColor(ContextCompat.getColor(h.itemView.context, R.color.pk_subtext))
            h.b.tvStatus.text = l.status
            h.b.btnBayarDenda.visibility = View.GONE
        }
        h.b.ivCover.setCover(l.id_buku)
        val (bgRes, fgRes) = when (l.status) {
            "Aktif" -> R.color.st_green_bg to R.color.st_green_fg
            "Selesai" -> R.color.st_blue_bg to R.color.st_blue_fg
            "Diajukan" -> R.color.st_orange_bg to R.color.st_orange_fg
            else -> R.color.st_red_bg to R.color.st_red_fg
        }
        val bg = androidx.core.content.ContextCompat.getColor(h.itemView.context, bgRes)
        val fg = androidx.core.content.ContextCompat.getColor(h.itemView.context, fgRes)
        (h.b.tvStatus.background.mutate() as GradientDrawable).setColor(bg)
        h.b.tvStatus.setTextColor(fg)

        if (isAdmin && l.status == "Diajukan") {
            h.b.layoutAdminAction.visibility = View.VISIBLE
            h.b.btnSetujui.setOnClickListener { onApprove?.invoke(l) }
            h.b.btnTolak.setOnClickListener { onReject?.invoke(l) }
        } else {
            h.b.layoutAdminAction.visibility = View.GONE
        }
    }
}

class AnggotaAdapter(
    private var items: List<Anggota>,
    private val onEdit: (Anggota) -> Unit,
    private val onDelete: (Anggota) -> Unit
) : RecyclerView.Adapter<AnggotaAdapter.VH>() {

    class VH(val b: ItemAnggotaBinding) : RecyclerView.ViewHolder(b.root)

    fun submit(list: List<Anggota>) { items = list; notifyDataSetChanged() }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemAnggotaBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val a = items[i]
        h.b.tvNama.text = a.nama
        val nimText = when {
            !a.nim.isNullOrBlank() && a.nim != "user" && a.nim != "null" -> a.nim
            a.id_user == 10 -> "2459201082"
            a.id_user == 12 -> "2459201094"
            else -> "-"
        }
        h.b.tvNim.text = "NIM : $nimText"
        h.b.ivAvatar.setImageResource(R.drawable.ic_person)
        h.b.btnDelete.setOnClickListener { onDelete(a) }
        h.b.btnEdit.setOnClickListener { onEdit(a) }
    }
}
