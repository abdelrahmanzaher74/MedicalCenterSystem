<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- Operations that a doctor asked for and that have no time yet. Reception plans them, and the doctor can take them back. --%>
<ol class="people">
    <c:forEach items="${requests}" var="o">
        <li id="o${o.id}"><m:mark name="${f:t(o.doctor.name)}" doctor="${o.doctor.id}"/>
            <div><strong><bdi><c:out value="${f:t(o.name)}"/></bdi></strong> <span class="with"><bdi><c:out value="${o.patient.name}"/></bdi><c:if test="${me.role ne 'DOCTOR'}">&#32;· <bdi><c:out value="${f:t(o.doctor.name)}"/></bdi></c:if>&#32;· ${f:length(o.minutes)}</span>
                <c:if test="${not empty o.requestNote}"><p class="note-text" dir="auto"><c:out value="${f:t(o.requestNote)}"/></p></c:if></div>
            <div class="end"><c:if test="${o.urgent}"><m:status value="URGENT"/></c:if></div>
            <div class="more actions change"><c:if test="${me.role ne 'DOCTOR'}"><a class="button small" href="operations?plan=${o.id}">${f:t('Choose a time')}</a></c:if>
                <form method="post" action="operations" data-confirm="${f:t('Cancel this operation?')}"><input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="${o.id}"><button class="quiet danger small">${f:t('Cancel')}</button></form></div></li>
    </c:forEach>
</ol>
