<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- A list to choose from. Options are "value:text" separated by commas, or a list of things with an id and a name. --%>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="value" required="false" type="java.lang.Object" %>
<%@ attribute name="options" required="false" %>
<%@ attribute name="items" required="false" type="java.lang.Object" %>
<%@ attribute name="required" required="false" type="java.lang.Boolean" %>
<%@ attribute name="none" required="false" %>
<c:set var="chosen" value="${not empty problem ? param[name] : value}"/>
<label class="field"><span>${f:t(label)}<c:if test="${not required}">&#32;<small>${f:t('optional')}</small></c:if></span>
    <select name="${name}"<c:if test="${required}"> required</c:if>>
        <option value="">${f:t(not empty none ? none : 'Choose')}</option>
        <c:forTokens items="${options}" delims="," var="option">
            <c:set var="key" value="${fn:substringBefore(option, ':')}"/>
            <option value="${key}"<c:if test="${key eq chosen}"> selected</c:if>>${f:t(fn:substringAfter(option, ':'))}</option>
        </c:forTokens>
        <c:forEach items="${items}" var="item">
            <option value="${item.id}"<c:if test="${item.id eq chosen}"> selected</c:if>><c:out value="${f:t(item.name)}"/></option>
        </c:forEach>
    </select>
</label>
