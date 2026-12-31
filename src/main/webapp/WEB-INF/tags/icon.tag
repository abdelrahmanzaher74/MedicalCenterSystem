<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="f" uri="format" %>
<%@ taglib prefix="m" tagdir="/WEB-INF/tags" %>
<%-- One drawing from assets/icons.svg. It stands next to a word, so screen readers skip it. --%>
<%@ attribute name="name" required="true" %>
<%@ attribute name="flip" required="false" type="java.lang.Boolean" %>
<svg class="icon${flip ? ' flip' : ''}" aria-hidden="true"><use href="${pageContext.request.contextPath}/assets/icons.svg?v=${version}#${name}"/></svg>
