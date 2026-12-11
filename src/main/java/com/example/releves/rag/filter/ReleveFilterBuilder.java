package com.example.releves.rag.filter;

import com.example.releves.rag.model.ReleveFilter;

import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ReleveFilterBuilder {

    public Filter.Expression build(ReleveFilter filter) {

        FilterExpressionBuilder builder =
                new FilterExpressionBuilder();

        List<FilterExpressionBuilder.Op> conditions =
                new ArrayList<>();

        addCondition(
                builder,
                conditions,
                "id_releve",
                filter.idReleve()
        );

        addCondition(
                builder,
                conditions,
                "pdl",
                filter.pdl()
        );

        addCondition(
                builder,
                conditions,
                "annee",
                filter.annee()
        );

        addCondition(
                builder,
                conditions,
                "mois",
                filter.mois()
        );

        addCondition(
                builder,
                conditions,
                "commune",
                filter.commune()
        );

        addCondition(
                builder,
                conditions,
                "anomalie",
                filter.anomalie()
        );

        if (conditions.isEmpty()) {
            return null;
        }

        FilterExpressionBuilder.Op expression =
                conditions.getFirst();

        for (int i = 1; i < conditions.size(); i++) {

            expression = builder.and(
                    expression,
                    conditions.get(i)
            );
        }

        return expression.build();
    }

    private void addCondition(
            FilterExpressionBuilder builder,
            List<FilterExpressionBuilder.Op> conditions,
            String metadataKey,
            Object value
    ) {

        if (value != null) {

            conditions.add(
                    builder.eq(metadataKey, value)
            );
        }
    }
}