package com.smarthealth.soap.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;

/** Feuille de soins certifiee : un acte medical cote en lettre-cle + repartition CNAM / patient. */
@XmlRootElement(name = "feuilleDeSoins")
@XmlAccessorType(XmlAccessType.FIELD)
public class FeuilleDeSoins {
    public String numero;            // ex : FS-2026-0001
    public String patientId;
    public String codeActe;          // lettre-cle : C, CS, V, K, URG, AMB
    public String libelleActe;
    public int coefficient;
    public double montantTotal;      // en dinars
    public int tauxRemboursement;
    public double partCNAM;
    public double partPatient;
    public String dateEmission;
    public String signature;         // "certification" simulee

    public FeuilleDeSoins() {
    }
}
