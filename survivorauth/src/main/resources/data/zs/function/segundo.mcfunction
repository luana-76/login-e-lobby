function zs:zumbi/horda/protecao
execute unless entity @s[tag=zs_em_horda] run function zs:sede/tick
function zs:molhado/tick
execute unless entity @s[tag=zs_em_horda] run function zs:frio/tick
execute unless entity @s[tag=zs_em_horda] run function zs:quente/tick
function zs:saude/sangramento
function zs:hud
function zs:infeccao/tick
function zs:doenca/tick
function zs:zumbi/horda/tick
function zs:zumbi/ruido
function zs:saude/desmaio_tick
function zs:saude/morfina_tick
