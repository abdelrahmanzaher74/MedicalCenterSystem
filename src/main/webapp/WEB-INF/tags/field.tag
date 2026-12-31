<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- One labelled field. After a mistake it keeps what the person typed. --%>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="value" required="false" type="java.lang.Object" %>
<%@ attribute name="type" required="false" %>
<%@ attribute name="required" required="false" type="java.lang.Boolean" %>
<%@ attribute name="max" required="false" %>
<%@ attribute name="hint" required="false" %>
<%@ attribute name="autocomplete" required="false" %>
<c:set var="shown" value="${not empty problem and type ne 'password' ? param[name] : value}"/>
<label class="field"><span>${f:t(label)}<c:if test="${not required}">&#32;<small>${f:t('optional')}</small></c:if></span>
    <input name="${name}" type="${empty type ? 'text' : type}" value="<c:out value="${shown}"/>" dir="auto"<c:if
        test="${required}"> required</c:if><c:if test="${not empty max}"> maxlength="${max}"</c:if><c:if
        test="${type eq 'number'}"> min="0" step="0.01"</c:if><c:if test="${not empty autocomplete}"> autocomplete="${autocomplete}"</c:if>>
    <c:if test="${not empty hint}"><small>${f:t(hint)}</small></c:if>
</label>
