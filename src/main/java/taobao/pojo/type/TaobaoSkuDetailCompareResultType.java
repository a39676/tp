package taobao.pojo.type;

public enum TaobaoSkuDetailCompareResultType {
	
	UNKNOW_ERROR("unknowError", -1),
	NORMAL("normal", 0),
	DIFFERENT_FOUND("differentFound", 1),
	NO_OLD_SKU("noOldSku", 2),
	NO_NEW_SKU("noNewSku", 3),
	;
	
	private String name;
	private Integer code;
	
	TaobaoSkuDetailCompareResultType(String name, Integer code) {
		this.name = name;
		this.code = code;
	}
	

	public String getName() {
		return name;
	}

	public Integer getCode() {
		return code;
	}

	public static TaobaoSkuDetailCompareResultType getType(String typeName) {
		for(TaobaoSkuDetailCompareResultType t : TaobaoSkuDetailCompareResultType.values()) {
			if(t.getName().equals(typeName)) {
				return t;
			}
		}
		return null;
	}
	
	public static TaobaoSkuDetailCompareResultType getType(Integer typeCode) {
		for(TaobaoSkuDetailCompareResultType t : TaobaoSkuDetailCompareResultType.values()) {
			if(t.getCode().equals(typeCode)) {
				return t;
			}
		}
		return null;
	}
}
