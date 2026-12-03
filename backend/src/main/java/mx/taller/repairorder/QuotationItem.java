package mx.taller.repairorder;

import java.math.*;
import jakarta.persistence.*;

@Entity @Table(name="cotizacion_conceptos")
public class QuotationItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="cotizacion_id",nullable=false) private Quotation quotation;
 @Column(nullable=false,length=250) private String concepto;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private QuotationItemType tipo;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal cantidad;
 @Column(name="precio_unitario",nullable=false,precision=14,scale=2) private BigDecimal precioUnitario;
 @Column(nullable=false,precision=14,scale=2) private BigDecimal importe;
 protected QuotationItem(){} QuotationItem(Quotation quotation,RepairOrderDtos.QuotationLine input){this.quotation=quotation;tipo=input.type();concepto=input.description().trim();cantidad=input.quantity().setScale(2,RoundingMode.HALF_UP);precioUnitario=input.unitPrice().setScale(2,RoundingMode.HALF_UP);importe=cantidad.multiply(precioUnitario).setScale(2,RoundingMode.HALF_UP);}
 public QuotationItemType getTipo(){return tipo;} public String getConcepto(){return concepto;} public BigDecimal getCantidad(){return cantidad;} public BigDecimal getPrecioUnitario(){return precioUnitario;} public BigDecimal getImporte(){return importe;}
}
