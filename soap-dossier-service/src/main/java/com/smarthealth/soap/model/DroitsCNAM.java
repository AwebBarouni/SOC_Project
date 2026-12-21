package com.smarthealth.soap.model;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlRootElement;

/** Resultat de la verification des droits d'un assure aupres de la CNAM. */
@XmlRootElement(name = "droitsCNAM")
@XmlAccessorType(XmlAccessType.FIELD)
public class DroitsCNAM {
    public String patientId;
    public String nomComplet;
    public String matriculeCNAM;      // numero d'assure (vignette CNAM)
    public String filiere;            // PUBLIQUE, PRIVEE, REMBOURSEMENT, APCI
    public boolean couvert;           // droits ouverts ou non
    public String codeActe;
    public int tauxRemboursement;     // 0, 50, 80 ou 100 %
    public String message;

    public DroitsCNAM() {
    }
}
