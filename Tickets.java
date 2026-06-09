import java.awt.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

public class Tickets extends JPanel {

    private final Color turquesa         = new Color(0, 190, 185);
    private final Color turquesaClaro    = new Color(235, 247, 247); 
    private final Color turquesaOscuro   = new Color(0, 160, 155);
    private final Color grisBorde        = new Color(215, 225, 225);
    private final Color grisTexto        = new Color(120, 120, 120);

    private final String url      = "jdbc:mysql://localhost:3306/proyecto_perron?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"; 
    private final String usuario  = "root"; 
    private final String password = "Mariana1"; 

    private DefaultTableModel modeloTabla;
    private JTable tabla;

    private JLabel lblContadorTotalTickets, lblContadorMontoTotal, lblContadorIva, lblContadorEfectivo;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField txtBuscarTicket;
    private JComboBox<String> cbMetodoPago;
    private JTextField txtFechaTicket; 

    public Tickets(ControladorNavegacion navegador) {
        setLayout(new BorderLayout());
        setBackground(turquesaClaro);

        JPanel sidebar = crearSidebar(navegador);
        JPanel principal = new JPanel(new BorderLayout(0, 15));
        principal.setBackground(turquesaClaro);
        principal.setBorder(new EmptyBorder(25, 25, 25, 25));

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(turquesaClaro);

        JLabel lblTitulo = new JLabel("Historial de Tickets de Venta");
        lblTitulo.setFont(new Font("Arial", Font.BOLD, 24));
        lblTitulo.setForeground(new Color(40, 60, 60));

        JButton btnNuevo = new JButton("+ Generar Ticket");
        btnNuevo.setBackground(turquesaOscuro); btnNuevo.setForeground(Color.WHITE);
        btnNuevo.setFont(new Font("Arial", Font.BOLD, 13)); btnNuevo.setPreferredSize(new Dimension(140, 35));
        btnNuevo.setCursor(new Cursor(Cursor.HAND_CURSOR)); btnNuevo.addActionListener(e -> abrirVentanaNuevoTicket());

        cabecera.add(lblTitulo, BorderLayout.WEST); cabecera.add(btnNuevo, BorderLayout.EAST);

        JPanel cuerpo = new JPanel(); cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS)); cuerpo.setBackground(turquesaClaro);

        JPanel panelFiltros = crearSeccionFiltros(); 
        JPanel panelTarjetas = crearSeccionTarjetas();
        JPanel panelTablaContenedor = crearSeccionTabla();

        cuerpo.add(panelFiltros); cuerpo.add(Box.createVerticalStrut(15));
        cuerpo.add(panelTarjetas); cuerpo.add(Box.createVerticalStrut(15));
        cuerpo.add(panelTablaContenedor);

        principal.add(cabecera, BorderLayout.NORTH); principal.add(cuerpo, BorderLayout.CENTER);
        add(sidebar, BorderLayout.WEST); add(principal, BorderLayout.CENTER);

        cargarDatosDesdeBD();
    }

    public void cargarDatosDesdeBD() {
        String query = "SELECT id_ticket, numero_ticket, fecha_hora, subtotal, iva, total, metodo_pago FROM ticket";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection con = DriverManager.getConnection(url, usuario, password);
                 Statement stmt = con.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
                modeloTabla.setRowCount(0);
                while (rs.next()) {
                    modeloTabla.addRow(new Object[]{
                        rs.getString("numero_ticket"), rs.getString("fecha_hora"),
                        String.format("$%,.2f", rs.getDouble("subtotal")), String.format("$%,.2f", rs.getDouble("iva")),
                        String.format("$%,.2f", rs.getDouble("total")), rs.getString("metodo_pago"), "", rs.getInt("id_ticket")
                    });
                }
                actualizarTarjetasEstadisticas();
            }
        } catch (Exception e) { JOptionPane.showMessageDialog(this, "Error: " + e.getMessage()); }
    }

    private void actualizarTarjetasEstadisticas() {
        int totalTickets = modeloTabla.getRowCount(); double sumaTotales = 0, sumaIva = 0; int transEfectivo = 0;
        for (int i = 0; i < totalTickets; i++) {
            try {
                sumaTotales += Double.parseDouble(modeloTabla.getValueAt(i, 4).toString().replace("$", "").replace(",", ""));
                sumaIva += Double.parseDouble(modeloTabla.getValueAt(i, 3).toString().replace("$", "").replace(",", ""));
                if ("Efectivo".equalsIgnoreCase(modeloTabla.getValueAt(i, 5).toString())) transEfectivo++;
            } catch (Exception e) {}
        }
        lblContadorTotalTickets.setText(String.valueOf(totalTickets)); lblContadorMontoTotal.setText(String.format("$%,.2f", sumaTotales));
        lblContadorIva.setText(String.format("$%,.2f", sumaIva)); lblContadorEfectivo.setText(String.valueOf(transEfectivo));
    }

    private void eliminarTicketDeBD(int idTicket, int filaModelo) {
        String sql = "DELETE FROM ticket WHERE id_ticket = ?";
        try (Connection con = DriverManager.getConnection(url, usuario, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idTicket);
            if (ps.executeUpdate() > 0) {
                modeloTabla.removeRow(filaModelo); actualizarTarjetasEstadisticas();
                JOptionPane.showMessageDialog(this, "Ticket eliminado de la base de datos.");
            }
        } catch (Exception e) { JOptionPane.showMessageDialog(this, "Error al eliminar: " + e.getMessage()); }
    }

    private void abrirVentanaNuevoTicket() {
        Window parentWindow = SwingUtilities.windowForComponent(this);
        JDialog dialogo = new JDialog(parentWindow, "Nuevo Ticket de Venta", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setSize(350, 250); dialogo.setLocationRelativeTo(parentWindow); dialogo.setLayout(new GridLayout(4, 2, 10, 10));

        JTextField txtTotal = new JTextField(); JComboBox<String> cbPago = new JComboBox<>(new String[]{"Efectivo", "Tarjeta", "Transferencia"});
        dialogo.add(new JLabel("  Monto Total ($):")); dialogo.add(txtTotal);
        dialogo.add(new JLabel("  Método de Pago:")); dialogo.add(cbPago);
        JButton btnSave = new JButton("Guardar en BD"); dialogo.add(new JLabel()); dialogo.add(btnSave);

        btnSave.addActionListener(e -> {
            try {
                double total = Double.parseDouble(txtTotal.getText().trim()); double subtotal = total / 1.16; double iva = total - subtotal;
                String metodo = cbPago.getSelectedItem().toString(); String tckNum = "TCK-" + (System.currentTimeMillis() % 100000);

                try (Connection con = DriverManager.getConnection(url, usuario, password)) {
                    int idVenta = 0;
                    PreparedStatement psV = con.prepareStatement("INSERT INTO venta (fecha, total) VALUES (NOW(), ?)", Statement.RETURN_GENERATED_KEYS);
                    psV.setDouble(1, total); psV.executeUpdate();
                    ResultSet rs = psV.getGeneratedKeys(); if (rs.next()) idVenta = rs.getInt(1);

                    PreparedStatement psT = con.prepareStatement("INSERT INTO ticket (numero_ticket, fecha_hora, subtotal, iva, total, metodo_pago, id_venta) VALUES (?, NOW(), ?, ?, ?, ?, ?)");
                    psT.setString(1, tckNum); psT.setDouble(2, subtotal); psT.setDouble(3, iva); psT.setDouble(4, total); psT.setString(5, metodo); psT.setInt(6, idVenta);
                    psT.executeUpdate();

                    dialogo.dispose(); cargarDatosDesdeBD();
                }
            } catch (Exception ex) { JOptionPane.showMessageDialog(dialogo, "Error: " + ex.getMessage()); }
        });
        dialogo.setVisible(true);
    }

    private JPanel crearSeccionFiltros() {
        JPanel panelFiltros = new JPanel(new BorderLayout(15, 0)); panelFiltros.setBackground(turquesaClaro); panelFiltros.setMaximumSize(new Dimension(Short.MAX_VALUE, 65));
        JPanel inputs = new JPanel(new GridLayout(1, 3, 15, 0)); inputs.setBackground(turquesaClaro);

        JPanel p1 = new JPanel(new BorderLayout(0, 5)); p1.setBackground(turquesaClaro);
        JLabel l1 = new JLabel("Buscar por N° Ticket"); txtBuscarTicket = new JTextField(); p1.add(l1, BorderLayout.NORTH); p1.add(txtBuscarTicket, BorderLayout.CENTER);

        JPanel p2 = new JPanel(new BorderLayout(0, 5)); p2.setBackground(turquesaClaro);
        JLabel l2 = new JLabel("Método de Pago"); cbMetodoPago = new JComboBox<>(new String[]{"Todos los métodos", "efectivo", "tarjeta", "transferencia"}); p2.add(l2, BorderLayout.NORTH); p2.add(cbMetodoPago, BorderLayout.CENTER);

        JPanel p3 = new JPanel(new BorderLayout(0, 5)); p3.setBackground(turquesaClaro);
        JLabel l3 = new JLabel("Filtrar por fecha"); txtFechaTicket = new JTextField(); p3.add(l3, BorderLayout.NORTH); p3.add(txtFechaTicket, BorderLayout.CENTER);

        inputs.add(p1); inputs.add(p2); inputs.add(p3); panelFiltros.add(inputs, BorderLayout.CENTER);

        DocumentListener dl = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { aplicarFiltroscombinados(); }
            @Override public void removeUpdate(DocumentEvent e) { aplicarFiltroscombinados(); }
            @Override public void changedUpdate(DocumentEvent e) { aplicarFiltroscombinados(); }
        };
        txtBuscarTicket.getDocument().addDocumentListener(dl); txtFechaTicket.getDocument().addDocumentListener(dl); cbMetodoPago.addActionListener(e -> aplicarFiltroscombinados());
        return panelFiltros;
    }

    private void aplicarFiltroscombinados() {
        if (sorter == null) return; java.util.List<RowFilter<Object, Object>> filtros = new java.util.ArrayList<>();
        if (!txtBuscarTicket.getText().trim().isEmpty()) filtros.add(RowFilter.regexFilter("(?i)" + txtBuscarTicket.getText().trim(), 0));
        if (!cbMetodoPago.getSelectedItem().toString().equals("Todos los métodos")) filtros.add(RowFilter.regexFilter("^" + cbMetodoPago.getSelectedItem().toString() + "$", 5));
        if (!txtFechaTicket.getText().trim().isEmpty()) filtros.add(RowFilter.regexFilter("(?i)" + txtFechaTicket.getText().trim(), 1));
        if (filtros.isEmpty()) sorter.setRowFilter(null); else sorter.setRowFilter(RowFilter.andFilter(filtros));
    }

    private JPanel crearSeccionTarjetas() {
        JPanel panelTarjetas = new JPanel(new GridLayout(1, 4, 15, 0)); panelTarjetas.setBackground(turquesaClaro);
        lblContadorTotalTickets = new JLabel("-"); lblContadorMontoTotal = new JLabel("-"); lblContadorIva = new JLabel("-"); lblContadorEfectivo = new JLabel("-");
        panelTarjetas.add(crearTarjetaEstadistica("Total Emitidos", lblContadorTotalTickets, "Cantidad", new Color(215, 230, 250)));
        panelTarjetas.add(crearTarjetaEstadistica("Ingresos Totales", lblContadorMontoTotal, "Acumulado", new Color(230, 247, 237)));
        panelTarjetas.add(crearTarjetaEstadistica("IVA Recaudado", lblContadorIva, "Impuesto", new Color(240, 230, 250)));
        panelTarjetas.add(crearTarjetaEstadistica("Ventas Efectivo", lblContadorEfectivo, "Transacciones", new Color(255, 245, 210)));
        return panelTarjetas;
    }

    private JPanel crearTarjetaEstadistica(String t, JLabel v, String s, Color c) {
        JPanel tarjeta = new JPanel(new BorderLayout(12, 0)); tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(grisBorde,1), BorderFactory.createEmptyBorder(10,12,10,12)));
        JPanel cc = new JPanel(); cc.setBackground(c); cc.setPreferredSize(new Dimension(35,35));
        JPanel txt = new JPanel(new GridLayout(3,1,0,2)); txt.setBackground(Color.WHITE);
        JLabel lt = new JLabel(t); lt.setFont(new Font("Arial", Font.PLAIN, 11)); v.setFont(new Font("Arial", Font.BOLD, 14));
        JLabel ls = new JLabel(s); ls.setFont(new Font("Arial", Font.PLAIN, 10)); txt.add(lt); txt.add(v); txt.add(ls);
        tarjeta.add(cc, BorderLayout.WEST); tarjeta.add(txt, BorderLayout.CENTER); return tarjeta;
    }

    private JPanel crearSeccionTabla() {
        JPanel contenedor = new JPanel(new BorderLayout()); contenedor.setBackground(Color.WHITE);
        String[] columnas = { "N° Ticket", "Fecha y Hora", "Subtotal", "IVA", "Total Venta", "Método Pago", "Acciones" };
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == 6; }
        };
        tabla = new JTable(modeloTabla); sorter = new TableRowSorter<>(modeloTabla); tabla.setRowSorter(sorter); tabla.setRowHeight(32);

        tabla.getColumnModel().getColumn(6).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(6).setCellRenderer(new PanelAccionesRenderer());
        tabla.getColumnModel().getColumn(6).setCellEditor(new PanelAccionesEditor());

        JScrollPane scroll = new JScrollPane(tabla); contenedor.add(scroll, BorderLayout.CENTER); return contenedor;
    }

private class PanelAccionesRenderer extends JPanel implements TableCellRenderer {
        public PanelAccionesRenderer() {
            setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4)); 
            setOpaque(true);
            String[] icons = {"Iconos/view.png", "Iconos/edit.png", "Iconos/trash.png"};
            for (String r : icons) {
                add(new JLabel(new ImageIcon(new ImageIcon(r).getImage().getScaledInstance(14, 14, Image.SCALE_SMOOTH))));
            }
        }

        @Override 
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            setBackground(s ? t.getSelectionBackground() : Color.WHITE); 
            return this;
        }
    }

    private class PanelAccionesEditor extends AbstractCellEditor implements TableCellEditor {
        private JPanel panel;
        public PanelAccionesEditor() {
            panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); panel.setBackground(Color.WHITE);
            JButton bView = new JButton(new ImageIcon(new ImageIcon("Iconos/view.png").getImage().getScaledInstance(14,14,Image.SCALE_SMOOTH)));
            JButton bEdit = new JButton(new ImageIcon(new ImageIcon("Iconos/edit.png").getImage().getScaledInstance(14,14,Image.SCALE_SMOOTH)));
            JButton bDel = new JButton(new ImageIcon(new ImageIcon("Iconos/trash.png").getImage().getScaledInstance(14,14,Image.SCALE_SMOOTH)));
            Dimension dim = new Dimension(22,22); bView.setPreferredSize(dim); bEdit.setPreferredSize(dim); bDel.setPreferredSize(dim);

            bDel.addActionListener(e -> {
                fireEditingStopped(); int fVis = tabla.getSelectedRow();
                if(fVis != -1) {
                    int fMod = tabla.convertRowIndexToModel(fVis);
                    int idReal = (int) modeloTabla.getValueAt(fMod, 7);
                    if(JOptionPane.showConfirmDialog(null, "¿Eliminar ticket?", "Alerta", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                        eliminarTicketDeBD(idReal, fMod);
                    }
                }
            });
            panel.add(bView); panel.add(bEdit); panel.add(bDel);
        }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) { return panel; }
        @Override public Object getCellEditorValue() { return ""; }
    }

private JPanel crearSidebar(ControladorNavegacion navegador) {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(turquesa);
        sidebar.setPreferredSize(new Dimension(200, 600));

        // Lista de opciones del menú
        String[][] items = {
            {"Iconos/home.png",             "INICIO"},
            {"Iconos/shopping-cart.png",    "VENTAS"},
            {"Iconos/cube.png",             "PRODUCTOS"},
            {"Iconos/users-alt.png",        "PROVEEDORES"},
            {"Iconos/truck-side.png",       "PEDIDOS"},
            {"Iconos/book-alt.png",         "REPORTES"},
            {"Iconos/users.png",            "USUARIOS"},
            {"Iconos/search-alt.png",       "TICKETS"},
            {"Iconos/sign-out-alt (1).png", "REGRESAR"}
        };

        for (String[] item : items) {
            String ruta = item[0];
            String texto = item[1];
            
            JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
            fila.setMaximumSize(new Dimension(200, 55));
            fila.setCursor(new Cursor(Cursor.HAND_CURSOR));
            fila.setBackground(turquesa);

            JLabel icono = new JLabel();
            ImageIcon img = new ImageIcon(ruta);
            if (img.getImage() != null) {
                icono.setIcon(new ImageIcon(img.getImage().getScaledInstance(24, 24, Image.SCALE_SMOOTH)));
            }

            JLabel lbl = new JLabel(texto);
            lbl.setForeground(Color.WHITE);
            lbl.setFont(new Font("Arial", Font.BOLD, 13));

            fila.add(icono);
            fila.add(lbl);

            // Efecto hover y navegación
            fila.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent e) { fila.setBackground(turquesaOscuro); }
                public void mouseExited(java.awt.event.MouseEvent e) { fila.setBackground(turquesa); }
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (navegador != null) {
                        switch (texto) {
                            case "INICIO"    -> navegador.mostrarPestana("INICIO");
                            case "VENTAS"    -> navegador.mostrarPestana("VENTAS");
                            case "PRODUCTOS" -> navegador.mostrarPestana("PRODUCTOS");
                            case "PEDIDOS"   -> navegador.mostrarPestana("PEDIDOS");
                            case "TICKETS"   -> navegador.mostrarPestana("TICKETS");
                            case "REGRESAR"  -> navegador.cerrarSesion();
                        }
                    }
                }
            });
            sidebar.add(fila);
        }
        return sidebar;
    }
}